package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.dao.SettingsDao;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AdminServiceTest {

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final SettingsDao settingsDao = new SettingsDao();
    private final TravelPackageService packageService = new TravelPackageService();
    private final BookingService bookingService = new BookingService();
    private final AuthService authService = new AuthService();
    private final AdminService adminService = new AdminService();

    private Admin admin;
    private TravelAgent agent;
    private Traveler traveler;
    private String suffix;
    private int hotelId;
    private int pendingHotelId;
    private int packageId;
    private final List<Integer> extraUserIds = new ArrayList<>();
    private final List<String> extraSettingKeys = new ArrayList<>();
    private String originalMaxBookings;

    @BeforeEach
    public void setup() throws TravelException {
        suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = PasswordUtil.hashPassword("Test@123");

        admin = new Admin(0, "Test Admin " + suffix, "adm-" + suffix + "@example.com", hash);
        userDao.save(admin);

        agent = new TravelAgent(0, "Test Agent " + suffix, "agt-" + suffix + "@example.com", hash);
        userDao.save(agent);

        traveler = new Traveler(0, "Test Traveler " + suffix, "trv-" + suffix + "@example.com", hash);
        userDao.save(traveler);

        HotelListing approvedHotel = new HotelListing(0, agent.getId(), "Adm Hotel " + suffix, 2500.0, 4, ListingStatus.APPROVED, "Jaipur");
        listingDao.save(approvedHotel);
        hotelId = approvedHotel.getId();

        HotelListing pendingHotel = new HotelListing(0, agent.getId(), "Adm Pending " + suffix, 1800.0, 2, ListingStatus.PENDING, "Udaipur");
        listingDao.save(pendingHotel);
        pendingHotelId = pendingHotel.getId();

        TravelPackage pkg = packageService.createPackage(
            agent.getId(), "Adm Pkg " + suffix, "Rajasthan", "Heritage tour", 3, 9999.0, true, Collections.singletonList(hotelId)
        );
        packageId = pkg.getId();
    }

    @AfterEach
    public void cleanup() throws SQLException {
        if (originalMaxBookings != null) {
            settingsDao.upsert("max_bookings_per_traveler", originalMaxBookings);
            originalMaxBookings = null;
        }
        for (String key : extraSettingKeys) {
            settingsDao.deleteByKey(key);
        }
        extraSettingKeys.clear();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            for (Integer extraId : extraUserIds) {
                if (extraId != null && extraId > 0) {
                    stmt.setInt(1, extraId);
                    stmt.executeUpdate();
                }
            }
            for (User u : new User[]{admin, agent, traveler}) {
                if (u != null && u.getId() > 0) {
                    stmt.setInt(1, u.getId());
                    stmt.executeUpdate();
                }
            }
        }
        extraUserIds.clear();
    }

    @Test
    public void testUserActivationGovernanceAndProtection() throws TravelException {
        List<User> found = adminService.getUsers(suffix, Role.TRAVELER, Boolean.TRUE);
        assertEquals(1, found.size());

        // Deactivate traveler -> login blocked
        adminService.setUserActiveStatus(traveler.getId(), admin.getId(), false);
        assertThrows(UnauthorizedActionException.class, () -> authService.login(traveler.getEmail(), "Test@123"));

        // Reactivate traveler -> login succeeds
        adminService.setUserActiveStatus(traveler.getId(), admin.getId(), true);
        assertEquals(traveler.getId(), authService.login(traveler.getEmail(), "Test@123").getId());

        // Cannot deactivate self or another admin
        assertThrows(UnauthorizedActionException.class, () ->
            adminService.setUserActiveStatus(admin.getId(), admin.getId(), false)
        );
    }

    @Test
    public void testListingApprovalPackagesBookingsStatsAndActivity() throws TravelException {
        AdminStats stats = adminService.computePlatformStats();
        assertTrue(stats.getTotalUsers() >= 3);
        assertTrue(stats.getTotalTravelers() >= 1);
        assertTrue(stats.getTotalAgents() >= 1);
        assertTrue(stats.getTotalListings() >= 2);
        assertTrue(stats.getTotalPackages() >= 1);

        // Approve pending listing
        adminService.updateListingApproval(pendingHotelId, ListingStatus.APPROVED);
        assertEquals(ListingStatus.APPROVED, listingDao.findById(pendingHotelId).getStatus());

        // Filter & delete listing
        assertEquals(2, adminService.getListings(suffix, ListingType.HOTEL, ListingStatus.APPROVED).size());
        adminService.deleteListing(pendingHotelId);
        assertNull(listingDao.findById(pendingHotelId));

        // Toggle package active state
        adminService.setPackageActiveStatus(packageId, false);
        assertFalse(packageService.getPackageForAgent(packageId, agent.getId()).isActive());
        adminService.deletePackage(packageId);
        assertTrue(adminService.getPackages(suffix, null).isEmpty());

        // Booking confirm + cancel restores availability
        Booking pendingBooking = new Booking(0, traveler.getId(), hotelId, BookingStatus.PENDING,
            LocalDate.now().plusDays(2), LocalDate.now().plusDays(4), 5000.0, LocalDateTime.now());
        bookingDao.save(pendingBooking);

        assertEquals(1, adminService.getBookings(suffix, BookingStatus.PENDING, ListingType.HOTEL).size());
        adminService.updateBookingStatus(pendingBooking.getId(), BookingStatus.CONFIRMED);
        assertEquals(BookingStatus.CONFIRMED, bookingDao.findById(pendingBooking.getId()).getStatus());

        adminService.updateBookingStatus(pendingBooking.getId(), BookingStatus.CANCELLED);
        assertEquals(BookingStatus.CANCELLED, bookingDao.findById(pendingBooking.getId()).getStatus());
        assertEquals(5, listingDao.findById(hotelId).getAvailableCount());

        assertFalse(adminService.getRecentPlatformActivity().isEmpty());
    }

    @Test
    public void testAdminUserCrudAndRoleGovernance() throws TravelException {
        User created = adminService.createUser(
            "Created User " + suffix,
            "created-" + suffix + "@example.com",
            "Pass@1234",
            Role.TRAVELER,
            true
        );
        assertNotNull(created);
        assertTrue(created.getId() > 0);
        extraUserIds.add(created.getId());
        assertEquals(Role.TRAVELER, created.getRole());

        // Promote to AGENT, rename, update password, deactivate, then reactivate
        User updated = adminService.updateUser(
            created.getId(),
            admin.getId(),
            "Updated Agent " + suffix,
            "updated-" + suffix + "@example.com",
            Role.AGENT,
            false,
            "NewPass@567"
        );
        assertEquals(Role.AGENT, updated.getRole());
        assertFalse(updated.isActive());
        assertThrows(UnauthorizedActionException.class, () ->
            authService.login("updated-" + suffix + "@example.com", "NewPass@567")
        );

        adminService.updateUser(
            created.getId(),
            admin.getId(),
            "Updated Agent " + suffix,
            "updated-" + suffix + "@example.com",
            Role.AGENT,
            true,
            null
        );
        assertEquals(created.getId(), authService.login("updated-" + suffix + "@example.com", "NewPass@567").getId());

        // Self-protection: admin cannot demote/deactivate or delete themselves
        assertThrows(UnauthorizedActionException.class, () ->
            adminService.updateUser(admin.getId(), admin.getId(), admin.getName(), admin.getEmail(), Role.TRAVELER, true, null)
        );
        assertThrows(UnauthorizedActionException.class, () ->
            adminService.deleteUser(admin.getId(), admin.getId())
        );

        // Hard delete user created by admin
        adminService.deleteUser(created.getId(), admin.getId());
        assertNull(userDao.findById(created.getId()));
        assertThrows(InvalidBookingException.class, () -> adminService.getUserById(created.getId()));
    }

    @Test
    public void testPersistentSystemSettingsAndMaxBookingsEnforcement() throws TravelException {
        SystemSetting existingMax = settingsDao.findByKey("max_bookings_per_traveler");
        originalMaxBookings = existingMax != null ? existingMax.getSettingValue() : "10";

        String customKey = "test_banner_" + suffix.toLowerCase();
        extraSettingKeys.add(customKey);
        adminService.saveSetting(customKey, "Monsoon Sale Live");

        SystemSetting savedCustom = settingsDao.findByKey(customKey);
        assertNotNull(savedCustom);
        assertEquals("Monsoon Sale Live", savedCustom.getSettingValue());
        assertTrue(adminService.getAllSettings().stream().anyMatch(s -> customKey.equals(s.getSettingKey())));

        // Core settings cannot be deleted; invalid values are rejected
        assertThrows(TravelException.class, () -> adminService.deleteSetting("site_name"));
        assertThrows(TravelException.class, () -> adminService.deleteSetting("max_bookings_per_traveler"));
        assertThrows(TravelException.class, () -> adminService.saveSetting("max_bookings_per_traveler", "0"));
        assertThrows(TravelException.class, () -> adminService.saveSetting("INVALID KEY!", "val"));

        adminService.deleteSetting(customKey);
        assertNull(settingsDao.findByKey(customKey));

        // Enforce max_bookings_per_traveler = 1 inside BookingService
        adminService.saveSetting("max_bookings_per_traveler", "1");
        bookingService.book(traveler.getId(), hotelId, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2));
        assertFalse(adminService.getBookings(suffix, null, ListingType.HOTEL).isEmpty());

        assertThrows(InvalidBookingException.class, () ->
            bookingService.book(traveler.getId(), hotelId, LocalDate.now().plusDays(4), LocalDate.now().plusDays(5))
        );
    }
}
