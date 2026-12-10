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
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class TravelPackageServiceTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final TravelPackageService packageService = new TravelPackageService();

    private int agent1Id;
    private int agent2Id;
    private int hotelId;
    private int carId;
    private int otherAgentHotelId;

    @BeforeEach
    public void setup() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = PasswordUtil.hashPassword("Test@123");

        TravelAgent a1 = new TravelAgent(0, "Pkg Agent 1", "pkg-a1-" + suffix + "@example.com", hash);
        userDao.save(a1);
        agent1Id = a1.getId();

        TravelAgent a2 = new TravelAgent(0, "Pkg Agent 2", "pkg-a2-" + suffix + "@example.com", hash);
        userDao.save(a2);
        agent2Id = a2.getId();

        HotelListing h1 = new HotelListing(0, agent1Id, "Pkg Hotel " + suffix, 3000.0, 5, ListingStatus.APPROVED, "Goa");
        listingDao.save(h1);
        hotelId = h1.getId();

        CarListing c1 = new CarListing(0, agent1Id, "Pkg Car " + suffix, 1500.0, 3, ListingStatus.APPROVED, "Goa", "SUV");
        listingDao.save(c1);
        carId = c1.getId();

        HotelListing h2 = new HotelListing(0, agent2Id, "Other Hotel " + suffix, 4000.0, 5, ListingStatus.APPROVED, "Goa");
        listingDao.save(h2);
        otherAgentHotelId = h2.getId();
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
    public void testPackageCrudFilteringAndOwnershipEnforcement() throws TravelException {
        TravelPackage created = packageService.createPackage(
            agent1Id,
            "Goa Luxury Bundle",
            "Goa",
            "Beach resort and SUV rental.",
            4,
            14500.00,
            true,
            Arrays.asList(hotelId, carId)
        );
        assertTrue(created.getId() > 0);
        assertEquals(2, created.getIncludedListings().size());

        List<TravelPackage> activeOnly = packageService.getAgentPackages(agent1Id, "Luxury", Boolean.TRUE);
        assertEquals(1, activeOnly.size());
        assertTrue(packageService.getAgentPackages(agent1Id, "Luxury", Boolean.FALSE).isEmpty());

        TravelPackage updated = packageService.updatePackage(
            created.getId(),
            agent1Id,
            "Goa Saver Bundle",
            "North Goa",
            "Updated package description.",
            3,
            11999.00,
            false,
            Collections.singletonList(hotelId)
        );
        assertEquals("Goa Saver Bundle", updated.getName());
        assertEquals(1, updated.getIncludedListings().size());
        assertFalse(updated.isActive());

        // Agent 2 cannot view, edit, or delete Agent 1's package
        assertThrows(UnauthorizedActionException.class, () -> packageService.getPackageForAgent(created.getId(), agent2Id));
        assertThrows(UnauthorizedActionException.class, () ->
            packageService.updatePackage(created.getId(), agent2Id, "Steal", "Goa", "Hijack attempt", 2, 100.0, true, null)
        );
        assertThrows(UnauthorizedActionException.class, () -> packageService.deletePackage(created.getId(), agent2Id));

        // Agent 1 cannot include Agent 2's listing in a package
        assertThrows(UnauthorizedActionException.class, () ->
            packageService.createPackage(agent1Id, "Cross", "Goa", "Invalid listing link", 2, 5000.0, true, Collections.singletonList(otherAgentHotelId))
        );

        // Input validation
        assertThrows(InvalidBookingException.class, () ->
            packageService.createPackage(agent1Id, "A", "Goa", "Valid desc", 0, 5000.0, true, null)
        );

        packageService.deletePackage(created.getId(), agent1Id);
        assertTrue(packageService.getAgentPackages(agent1Id, null, null).isEmpty());
    }
}
