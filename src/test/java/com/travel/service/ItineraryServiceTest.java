package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.dao.UserDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.*;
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
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ItineraryServiceTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final BookingService bookingService = new BookingService();
    private final ItineraryService itineraryService = new ItineraryService();

    private int agentId;
    private int traveler1Id;
    private int traveler2Id;
    private int hotelId;
    private int flightId;
    private int carId;

    @BeforeEach
    public void setup() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = PasswordUtil.hashPassword("Test@123");

        TravelAgent agent = new TravelAgent(0, "Itin Agent", "itin-ag-" + suffix + "@example.com", hash);
        userDao.save(agent);
        agentId = agent.getId();

        Traveler t1 = new Traveler(0, "Itin Traveler 1", "itin-t1-" + suffix + "@example.com", hash);
        userDao.save(t1);
        traveler1Id = t1.getId();

        Traveler t2 = new Traveler(0, "Itin Traveler 2", "itin-t2-" + suffix + "@example.com", hash);
        userDao.save(t2);
        traveler2Id = t2.getId();

        HotelListing hotel = new HotelListing(0, agentId, "Itin Hotel " + suffix, 2000.00, 5, ListingStatus.APPROVED, "Goa");
        listingDao.save(hotel);
        hotelId = hotel.getId();

        LocalDateTime dep = LocalDateTime.now().plusDays(10).withHour(8).withMinute(0).withSecond(0).withNano(0);
        FlightListing flight = new FlightListing(
            0, agentId, "Itin Flight " + suffix, 4500.00, 5, ListingStatus.APPROVED,
            "IndiGo", "6E-ITN", "Delhi", "Goa", dep, dep.plusHours(2)
        );
        listingDao.save(flight);
        flightId = flight.getId();

        CarListing car = new CarListing(0, agentId, "Itin Car " + suffix, 1500.00, 5, ListingStatus.APPROVED, "Goa", "SUV");
        listingDao.save(car);
        carId = car.getId();
    }

    @AfterEach
    public void cleanup() throws SQLException {
        for (int lid : new int[]{hotelId, flightId, carId}) {
            if (lid > 0) listingDao.delete(lid);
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
    public void testCreateUpdateActivitiesBookingsCostAndDelete() throws TravelException {
        LocalDate start = LocalDate.now().plusDays(10);
        LocalDate end = start.plusDays(2); // 3 days

        Itinerary created = itineraryService.createItinerary(traveler1Id, "Goa Trip", "Goa", start, end, 20000.00);
        assertTrue(created.getId() > 0);

        // Add activities on Day 1 and Day 2
        ItineraryActivity a1 = itineraryService.addActivity(created.getId(), traveler1Id, 1, LocalTime.of(11, 0), "Baga", "Beach walk", 500.00);
        itineraryService.addActivity(created.getId(), traveler1Id, 2, LocalTime.of(16, 0), "Chapora Fort", "Sunset point", 300.00);

        // Out-of-range day rejected
        assertThrows(InvalidBookingException.class, () ->
            itineraryService.addActivity(created.getId(), traveler1Id, 4, LocalTime.of(9, 0), "X", "Invalid day", 100.00)
        );

        // Shortening trip below Day 2 while Day 2 activity exists is rejected
        assertThrows(InvalidBookingException.class, () ->
            itineraryService.updateItinerary(created.getId(), traveler1Id, "Goa Trip", "Goa", start, start, 20000.00)
        );

        // Book Hotel (2 nights = 4000), Flight (4500), Rental Car (2 days = 3000)
        bookingService.book(traveler1Id, hotelId, start, end);
        bookingService.book(traveler1Id, flightId, start, start);
        bookingService.book(traveler1Id, carId, start, end);

        List<Booking> travelerBookings = bookingDao.findByTraveler(traveler1Id);
        assertEquals(3, travelerBookings.size());

        for (Booking b : travelerBookings) {
            itineraryService.linkBooking(created.getId(), b.getId(), traveler1Id);
        }

        // Duplicate link prevented (no double-counting)
        int firstBookingId = travelerBookings.get(0).getId();
        assertThrows(InvalidBookingException.class, () ->
            itineraryService.linkBooking(created.getId(), firstBookingId, traveler1Id)
        );

        Itinerary hydrated = itineraryService.getItinerary(created.getId(), traveler1Id);
        assertEquals(3, hydrated.getLinkedBookings().size());
        assertEquals(2, hydrated.getActivities().size());
        // Bookings: 4000 (hotel) + 4500 (flight) + 3000 (car) = 11500; Activities: 500 + 300 = 800; Total = 12300
        assertEquals(11500.00, hydrated.getBookingsCost(), 0.001);
        assertEquals(800.00, hydrated.getActivitiesCost(), 0.001);
        assertEquals(12300.00, hydrated.getTotalEstimatedCost(), 0.001);

        // Update trip name & budget, remove one activity
        itineraryService.deleteActivity(created.getId(), a1.getId(), traveler1Id);
        Itinerary updated = itineraryService.updateItinerary(created.getId(), traveler1Id, "Updated Goa Trip", "North Goa", start, end, 15000.00);
        assertEquals("Updated Goa Trip", updated.getName());
        assertEquals(11800.00, updated.getTotalEstimatedCost(), 0.001);

        // Delete itinerary; verify bookings still exist in MySQL
        itineraryService.deleteItinerary(created.getId(), traveler1Id);
        assertTrue(itineraryService.getTravelerItineraries(traveler1Id).isEmpty());
        assertEquals(3, bookingDao.findByTraveler(traveler1Id).size());
    }

    @Test
    public void testOwnershipDatesAndCancelledBookingProtection() throws TravelException {
        LocalDate start = LocalDate.now().plusDays(5);
        LocalDate end = start.plusDays(3);

        // Date validation
        assertThrows(InvalidBookingException.class, () ->
            itineraryService.createItinerary(traveler1Id, "Past", "Delhi", LocalDate.now().minusDays(1), end, 5000)
        );
        assertThrows(InvalidBookingException.class, () ->
            itineraryService.createItinerary(traveler1Id, "Backwards", "Delhi", end, start, 5000)
        );

        Itinerary it = itineraryService.createItinerary(traveler1Id, "Owner Trip", "Delhi", start, end, 10000);

        // Traveler 2 cannot access, edit, add activity, link booking, or delete Traveler 1's itinerary
        assertThrows(UnauthorizedActionException.class, () -> itineraryService.getItinerary(it.getId(), traveler2Id));
        assertThrows(UnauthorizedActionException.class, () -> itineraryService.updateItinerary(it.getId(), traveler2Id, "Hacked", "Goa", start, end, 100));
        assertThrows(UnauthorizedActionException.class, () -> itineraryService.addActivity(it.getId(), traveler2Id, 1, LocalTime.NOON, "Loc", "Desc", 10));
        assertThrows(UnauthorizedActionException.class, () -> itineraryService.deleteItinerary(it.getId(), traveler2Id));

        // Traveler 1 cannot link Traveler 2's booking
        bookingService.book(traveler2Id, hotelId, start, end);
        int t2BookingId = bookingDao.findByTraveler(traveler2Id).get(0).getId();
        assertThrows(UnauthorizedActionException.class, () -> itineraryService.linkBooking(it.getId(), t2BookingId, traveler1Id));

        // Cancelled booking cannot be linked
        bookingService.cancel(t2BookingId, traveler2Id);
        Itinerary t2It = itineraryService.createItinerary(traveler2Id, "T2 Trip", "Goa", start, end, 10000);
        assertThrows(InvalidBookingException.class, () -> itineraryService.linkBooking(t2It.getId(), t2BookingId, traveler2Id));
    }
}
