package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.dao.UserDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.NoAvailabilityException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.AgentBookingView;
import com.travel.model.AgentStats;
import com.travel.model.Booking;
import com.travel.model.BookingStatus;
import com.travel.model.CarListing;
import com.travel.model.FlightListing;
import com.travel.model.HotelListing;
import com.travel.model.Listing;
import com.travel.model.ListingStatus;
import com.travel.model.ListingType;
import com.travel.model.TravelAgent;
import com.travel.model.Traveler;
import com.travel.util.DBConnection;
import com.travel.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

public class BookingServiceTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final BookingService bookingService = new BookingService();

    private int agentId;
    private int traveler1Id;
    private int traveler2Id;
    private int testListingId;
    private int testFlightId;
    private int testCarId;

    @BeforeEach
    public void setup() {
        String suffix = UUID.randomUUID().toString();
        String hash = PasswordUtil.hashPassword("Test@123");

        TravelAgent agent = new TravelAgent(0, "Test Agent", "agent-" + suffix + "@example.com", hash);
        userDao.save(agent);
        agentId = agent.getId();

        Traveler t1 = new Traveler(0, "Test Traveler 1", "t1-" + suffix + "@example.com", hash);
        userDao.save(t1);
        traveler1Id = t1.getId();

        Traveler t2 = new Traveler(0, "Test Traveler 2", "t2-" + suffix + "@example.com", hash);
        userDao.save(t2);
        traveler2Id = t2.getId();

        HotelListing hotel = new HotelListing(0, agentId, "Isolated Test Hotel " + suffix, 150.00, 1, ListingStatus.APPROVED, "TestCity");
        listingDao.save(hotel);
        testListingId = hotel.getId();
    }

    @AfterEach
    public void teardown() throws SQLException {
        // Delete test listings and test users; ON DELETE CASCADE removes child details and test bookings
        if (testListingId > 0) {
            listingDao.delete(testListingId);
        }
        if (testFlightId > 0) {
            listingDao.delete(testFlightId);
            testFlightId = 0;
        }
        if (testCarId > 0) {
            listingDao.delete(testCarId);
            testCarId = 0;
        }
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            for (int uid : new int[]{agentId, traveler1Id, traveler2Id}) {
                if (uid > 0) {
                    stmt.setInt(1, uid);
                    stmt.executeUpdate();
                }
            }
        }
    }

    @Test
    public void testDoubleBookingLastItem() throws TravelException {
        bookingService.book(traveler1Id, testListingId, LocalDate.now().plusDays(1), LocalDate.now().plusDays(5));

        assertThrows(NoAvailabilityException.class, () ->
            bookingService.book(traveler2Id, testListingId, LocalDate.now().plusDays(2), LocalDate.now().plusDays(6))
        );
    }

    @Test
    public void testInvalidBookingDatesRejected() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testListingId, null, tomorrow));
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testListingId, LocalDate.now().minusDays(1), tomorrow));
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testListingId, tomorrow.plusDays(2), tomorrow));
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testListingId, tomorrow, tomorrow));
    }

    @Test
    public void testDuplicateOverlappingBookingRejected() throws TravelException {
        Listing hotel = listingDao.findById(testListingId);
        hotel.setAvailableCount(3);
        listingDao.update(hotel);

        LocalDate checkIn = LocalDate.now().plusDays(2);
        LocalDate checkOut = LocalDate.now().plusDays(5);
        bookingService.book(traveler1Id, testListingId, checkIn, checkOut);

        assertThrows(InvalidBookingException.class, () ->
            bookingService.book(traveler1Id, testListingId, checkIn.plusDays(1), checkOut.plusDays(1))
        );
        // Back-to-back stay starting on checkout day is allowed
        bookingService.book(traveler1Id, testListingId, checkOut, checkOut.plusDays(2));
        assertEquals(1, listingDao.findById(testListingId).getAvailableCount());
    }

    @Test
    public void testCancelBookingRestoresAvailabilityAndPreventsDuplicateCancel() throws TravelException {
        bookingService.book(traveler1Id, testListingId, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        assertEquals(0, listingDao.findById(testListingId).getAvailableCount());

        List<Booking> bookings = bookingDao.findByTraveler(traveler1Id);
        assertEquals(1, bookings.size());
        int bookingId = bookings.get(0).getId();

        assertThrows(UnauthorizedActionException.class, () -> bookingService.cancel(bookingId, traveler2Id));

        bookingService.cancel(bookingId, traveler1Id);
        assertEquals(BookingStatus.CANCELLED, bookingDao.findById(bookingId).getStatus());
        assertEquals(1, listingDao.findById(testListingId).getAvailableCount());

        // Second cancel must fail and must not double-increment availability
        assertThrows(InvalidBookingException.class, () -> bookingService.cancel(bookingId, traveler1Id));
        assertEquals(1, listingDao.findById(testListingId).getAvailableCount());
    }

    @Test
    public void testConcurrentCancelRestoresAvailabilityOnce() throws Exception {
        bookingService.book(traveler1Id, testListingId, LocalDate.now().plusDays(1), LocalDate.now().plusDays(3));
        int bookingId = bookingDao.findByTraveler(traveler1Id).get(0).getId();

        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Boolean>> tasks = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                tasks.add(() -> {
                    try {
                        bookingService.cancel(bookingId, traveler1Id);
                        return true;
                    } catch (InvalidBookingException e) {
                        return false;
                    }
                });
            }
            List<Future<Boolean>> results = pool.invokeAll(tasks);
            int successes = 0;
            for (Future<Boolean> f : results) {
                if (Boolean.TRUE.equals(f.get())) successes++;
            }
            assertEquals(1, successes, "Exactly one concurrent cancel call should succeed");
            assertEquals(1, listingDao.findById(testListingId).getAvailableCount());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void testFlightBookingPreventOverbookingAndCancelRestoresSeat() throws TravelException {
        LocalDateTime dep = LocalDateTime.now().plusDays(7).withHour(10).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime arr = dep.plusHours(2);
        FlightListing flight = new FlightListing(
            0, agentId, "IndiGo 6E-999 (DEL -> BOM)", 5200.00, 1, ListingStatus.APPROVED,
            "IndiGo", "6E-999", "Delhi", "Mumbai", dep, arr
        );
        listingDao.save(flight);
        testFlightId = flight.getId();

        // Book last seat
        bookingService.book(traveler1Id, testFlightId, dep.toLocalDate(), arr.toLocalDate());
        assertEquals(0, listingDao.findById(testFlightId).getAvailableCount());

        // Second traveler overbooking must fail
        assertThrows(NoAvailabilityException.class, () ->
            bookingService.book(traveler2Id, testFlightId, dep.toLocalDate(), arr.toLocalDate())
        );

        // Cancel flight ticket and verify seat is restored
        int bookingId = bookingDao.findByTraveler(traveler1Id).get(0).getId();
        bookingService.cancel(bookingId, traveler1Id);
        assertEquals(BookingStatus.CANCELLED, bookingDao.findById(bookingId).getStatus());
        assertEquals(1, listingDao.findById(testFlightId).getAvailableCount());
    }

    @Test
    public void testDepartedFlightCannotBeBooked() {
        LocalDateTime pastDep = LocalDateTime.now().minusDays(1);
        LocalDateTime pastArr = pastDep.plusHours(2);
        FlightListing pastFlight = new FlightListing(
            0, agentId, "Past Flight", 3000.00, 10, ListingStatus.APPROVED,
            "Air India", "AI-001", "Delhi", "Goa", pastDep, pastArr
        );
        listingDao.save(pastFlight);
        testFlightId = pastFlight.getId();

        assertThrows(InvalidBookingException.class, () ->
            bookingService.book(traveler1Id, testFlightId, LocalDate.now(), LocalDate.now())
        );
    }

    @Test
    public void testCarBookingCalculatesPriceAndPreventsOverlappingDates() throws TravelException {
        CarListing car = new CarListing(
            0, agentId, "Test Innova Crysta", 2500.00, 2, ListingStatus.APPROVED,
            "Jaipur", "SUV"
        );
        listingDao.save(car);
        testCarId = car.getId();

        LocalDate pickup = LocalDate.now().plusDays(2);
        LocalDate ret = pickup.plusDays(3); // 3 days -> 7500.00

        bookingService.book(traveler1Id, testCarId, pickup, ret);

        List<Booking> bookings = bookingDao.findByTraveler(traveler1Id);
        assertEquals(1, bookings.size());
        assertEquals(7500.00, bookings.get(0).getTotalPrice(), 0.001);
        assertEquals(1, listingDao.findById(testCarId).getAvailableCount());

        // Overlapping date range for same traveler must fail
        assertThrows(InvalidBookingException.class, () ->
            bookingService.book(traveler1Id, testCarId, pickup.plusDays(1), ret.plusDays(1))
        );

        // Back-to-back rental starting on return date is allowed (2 days -> 5000.00)
        bookingService.book(traveler1Id, testCarId, ret, ret.plusDays(2));
        assertEquals(0, listingDao.findById(testCarId).getAvailableCount());

        // Overbooking when 0 cars available must fail
        assertThrows(NoAvailabilityException.class, () ->
            bookingService.book(traveler2Id, testCarId, pickup, ret)
        );
    }

    @Test
    public void testCarBookingDateValidationAndCancellationRestoresAvailability() throws TravelException {
        CarListing car = new CarListing(
            0, agentId, "Test Dzire", 1800.00, 1, ListingStatus.APPROVED,
            "Pune", "Sedan"
        );
        listingDao.save(car);
        testCarId = car.getId();

        LocalDate tomorrow = LocalDate.now().plusDays(1);
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testCarId, LocalDate.now().minusDays(1), tomorrow));
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testCarId, tomorrow, tomorrow));
        assertThrows(InvalidBookingException.class, () -> bookingService.book(traveler1Id, testCarId, tomorrow.plusDays(2), tomorrow));

        bookingService.book(traveler1Id, testCarId, tomorrow, tomorrow.plusDays(2));
        assertEquals(0, listingDao.findById(testCarId).getAvailableCount());

        int bookingId = bookingDao.findByTraveler(traveler1Id).get(0).getId();
        assertEquals(3600.00, bookingDao.findById(bookingId).getTotalPrice(), 0.001);

        bookingService.cancel(bookingId, traveler1Id);
        assertEquals(BookingStatus.CANCELLED, bookingDao.findById(bookingId).getStatus());
        assertEquals(1, listingDao.findById(testCarId).getAvailableCount());

        // Duplicate cancellation must fail without double-restoring availability
        assertThrows(InvalidBookingException.class, () -> bookingService.cancel(bookingId, traveler1Id));
        assertEquals(1, listingDao.findById(testCarId).getAvailableCount());
    }

    @Test
    public void testAgentStatsAndBookingManagementWithOwnership() throws TravelException {
        LocalDate start = LocalDate.now().plusDays(3);
        LocalDate end = start.plusDays(2); // 2 nights * 150 = 300.00
        bookingService.book(traveler1Id, testListingId, start, end);

        CarListing car = new CarListing(0, agentId, "Agent Stats Car", 1000.0, 2, ListingStatus.APPROVED, "Delhi", "SUV");
        listingDao.save(car);
        testCarId = car.getId();

        // Save a PENDING car booking directly via DAO to verify agent confirm flow
        Booking pendingCarBooking = new Booking(0, traveler2Id, testCarId, BookingStatus.PENDING, start, end, 2000.0, LocalDateTime.now());
        bookingDao.save(pendingCarBooking);

        AgentStats initialStats = bookingService.computeAgentStats(agentId, 2, 1);
        assertEquals(2, initialStats.getTotalBookings());
        assertEquals(1, initialStats.getConfirmedBookings());
        assertEquals(1, initialStats.getPendingBookings());
        assertEquals(300.00, initialStats.getTotalRevenue(), 0.001);

        // Unauthorized other agent cannot confirm or cancel
        int otherAgentId = traveler2Id;
        assertThrows(UnauthorizedActionException.class, () ->
            bookingService.agentUpdateBookingStatus(pendingCarBooking.getId(), otherAgentId, BookingStatus.CONFIRMED)
        );

        // Owner agent confirms pending booking -> revenue increases
        bookingService.agentUpdateBookingStatus(pendingCarBooking.getId(), agentId, BookingStatus.CONFIRMED);
        AgentStats confirmedStats = bookingService.computeAgentStats(agentId, 2, 1);
        assertEquals(2, confirmedStats.getConfirmedBookings());
        assertEquals(2300.00, confirmedStats.getTotalRevenue(), 0.001);
        assertEquals(2000.00, confirmedStats.getCarRevenue(), 0.001);

        // Owner agent cancels booking -> cancelled count increments & car availability restores
        bookingService.agentUpdateBookingStatus(pendingCarBooking.getId(), agentId, BookingStatus.CANCELLED);
        assertEquals(3, listingDao.findById(testCarId).getAvailableCount());
        AgentStats afterCancel = bookingService.computeAgentStats(agentId, 2, 1);
        assertEquals(1, afterCancel.getCancelledBookings());
        assertEquals(300.00, afterCancel.getTotalRevenue(), 0.001);

        // Filtered view check
        List<AgentBookingView> cancelledCars = bookingService.getAgentBookings(agentId, "Stats Car", BookingStatus.CANCELLED, ListingType.CAR);
        assertEquals(1, cancelledCars.size());
    }
}
