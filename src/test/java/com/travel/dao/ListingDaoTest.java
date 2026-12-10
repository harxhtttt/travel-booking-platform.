package com.travel.dao;

import com.travel.model.CarListing;
import com.travel.model.FlightListing;
import com.travel.model.HotelListing;
import com.travel.model.Listing;
import com.travel.model.ListingStatus;
import com.travel.model.ListingType;
import com.travel.model.TravelAgent;
import com.travel.util.DBConnection;
import com.travel.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ListingDaoTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private int createdAgentId;
    private int createdListingId;

    @AfterEach
    public void cleanup() throws SQLException {
        if (createdListingId > 0) {
            listingDao.delete(createdListingId);
            createdListingId = 0;
        }
        if (createdAgentId > 0) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
                stmt.setInt(1, createdAgentId);
                stmt.executeUpdate();
            }
            createdAgentId = 0;
        }
    }

    @Test
    public void testFindApprovedHotels() {
        List<Listing> hotels = listingDao.findByTypeAndStatus(ListingType.HOTEL, ListingStatus.APPROVED);
        assertNotNull(hotels);
        assertFalse(hotels.isEmpty(), "Should find approved hotels in database");
    }

    @Test
    public void testSearchApprovedEscapesWildcardsAndHandlesEmptyInput() {
        String suffix = UUID.randomUUID().toString();
        TravelAgent agent = new TravelAgent(0, "Search Agent", "search-" + suffix + "@example.com", PasswordUtil.hashPassword("Test@123"));
        userDao.save(agent);
        createdAgentId = agent.getId();

        HotelListing hotel = new HotelListing(0, createdAgentId, "UniqueHaven-" + suffix, 200.0, 5, ListingStatus.APPROVED, "UniqueCity-" + suffix);
        listingDao.save(hotel);
        createdListingId = hotel.getId();

        assertTrue(listingDao.searchApproved(ListingType.HOTEL, null).isEmpty());
        assertTrue(listingDao.searchApproved(ListingType.HOTEL, "   ").isEmpty());
        assertTrue(listingDao.searchApproved(ListingType.HOTEL, "%").isEmpty());

        List<Listing> matches = listingDao.searchApproved(ListingType.HOTEL, "UniqueHaven-" + suffix);
        assertEquals(1, matches.size());
        assertEquals(createdListingId, matches.get(0).getId());
    }

    @Test
    public void testSaveAndSearchApprovedFlights() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        TravelAgent agent = new TravelAgent(0, "Flight Agent", "fl-agent-" + suffix + "@example.com", PasswordUtil.hashPassword("Test@123"));
        userDao.save(agent);
        createdAgentId = agent.getId();

        LocalDateTime dep = LocalDateTime.now().plusDays(10).withHour(9).withMinute(30).withSecond(0).withNano(0);
        LocalDateTime arr = dep.plusHours(2);
        FlightListing flight = new FlightListing(
            0, createdAgentId, "TestAir TA-" + suffix, 4500.00, 12, ListingStatus.APPROVED,
            "TestAir", "TA-" + suffix, "Origin-" + suffix, "Dest-" + suffix, dep, arr
        );
        listingDao.save(flight);
        createdListingId = flight.getId();

        Listing loaded = listingDao.findById(createdListingId);
        assertInstanceOf(FlightListing.class, loaded);
        FlightListing loadedFlight = (FlightListing) loaded;
        assertEquals("TestAir", loadedFlight.getAirlineName());
        assertEquals("TA-" + suffix, loadedFlight.getFlightNumber());
        assertEquals(dep, loadedFlight.getDepartureTime());
        assertEquals(arr, loadedFlight.getArrivalTime());

        List<FlightListing> found = listingDao.searchApprovedFlights("Origin-" + suffix, "Dest-" + suffix, dep.toLocalDate());
        assertEquals(1, found.size());
        assertEquals(createdListingId, found.get(0).getId());

        assertTrue(listingDao.searchApprovedFlights("Origin-" + suffix, "Dest-" + suffix, dep.toLocalDate().plusDays(1)).isEmpty());
    }

    @Test
    public void testSaveAndSearchApprovedCars() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        TravelAgent agent = new TravelAgent(0, "Car Agent", "car-agent-" + suffix + "@example.com", PasswordUtil.hashPassword("Test@123"));
        userDao.save(agent);
        createdAgentId = agent.getId();

        CarListing car = new CarListing(
            0, createdAgentId, "Test Sedan " + suffix, 2100.00, 4, ListingStatus.APPROVED,
            "City-" + suffix, "Sedan-" + suffix
        );
        listingDao.save(car);
        createdListingId = car.getId();

        Listing loaded = listingDao.findById(createdListingId);
        assertInstanceOf(CarListing.class, loaded);
        CarListing loadedCar = (CarListing) loaded;
        assertEquals("City-" + suffix, loadedCar.getPickupCity());
        assertEquals("Sedan-" + suffix, loadedCar.getCarType());

        List<CarListing> found = listingDao.searchApprovedCars("city-" + suffix, "sedan-" + suffix);
        assertEquals(1, found.size());
        assertEquals(createdListingId, found.get(0).getId());
        assertTrue(listingDao.searchApprovedCars("OtherCity-" + suffix, null).isEmpty());
    }
}
