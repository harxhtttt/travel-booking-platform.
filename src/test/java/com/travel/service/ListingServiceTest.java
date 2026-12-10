package com.travel.service;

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
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class ListingServiceTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final ListingService listingService = new ListingService();

    private int agent1Id;
    private int agent2Id;
    private int hotelId;
    private int carId;

    @BeforeEach
    public void setup() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = PasswordUtil.hashPassword("Test@123");

        TravelAgent a1 = new TravelAgent(0, "Lst Agent 1", "lst-a1-" + suffix + "@example.com", hash);
        userDao.save(a1);
        agent1Id = a1.getId();

        TravelAgent a2 = new TravelAgent(0, "Lst Agent 2", "lst-a2-" + suffix + "@example.com", hash);
        userDao.save(a2);
        agent2Id = a2.getId();

        HotelListing hotel = new HotelListing(0, agent1Id, "Seaview Suites", 3500.0, 8, ListingStatus.APPROVED, "Kochi");
        listingDao.save(hotel);
        hotelId = hotel.getId();

        CarListing car = new CarListing(0, agent1Id, "City Compact", 1200.0, 4, ListingStatus.PENDING, "Kochi", "Hatchback");
        listingDao.save(car);
        carId = car.getId();
    }

    @AfterEach
    public void cleanup() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            for (int uid : new int[]{agent1Id, agent2Id}) {
                if (uid > 0) {
                    stmt.setInt(1, uid);
                    stmt.executeUpdate();
                }
            }
        }
    }

    @Test
    public void testAgentListingFilteringUpdateDeleteAndOwnership() throws TravelException {
        List<Listing> hotels = listingService.getAgentListings(agent1Id, "Seaview", ListingType.HOTEL, ListingStatus.APPROVED);
        assertEquals(1, hotels.size());
        assertEquals(hotelId, hotels.get(0).getId());

        List<Listing> pendingCars = listingService.getAgentListings(agent1Id, null, ListingType.CAR, ListingStatus.PENDING);
        assertEquals(1, pendingCars.size());

        listingService.updateAgentListing(hotelId, agent1Id, "Seaview Grand Suites", 4100.0, 10);
        Listing updated = listingDao.findById(hotelId);
        assertEquals("Seaview Grand Suites", updated.getTitle());
        assertEquals(4100.0, updated.getPrice(), 0.001);
        assertEquals(10, updated.getAvailableCount());

        // Validation & ownership checks
        assertThrows(InvalidBookingException.class, () -> listingService.updateAgentListing(hotelId, agent1Id, "Valid", -50, 5));
        assertThrows(InvalidBookingException.class, () -> listingService.updateAgentListing(hotelId, agent1Id, "Valid", 100, -1));
        assertThrows(UnauthorizedActionException.class, () -> listingService.updateAgentListing(hotelId, agent2Id, "Hacked", 100, 1));
        assertThrows(UnauthorizedActionException.class, () -> listingService.deleteAgentListing(carId, agent2Id));

        listingService.deleteAgentListing(carId, agent1Id);
        assertNull(listingDao.findById(carId));
    }
}
