package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.dao.SettingsDao;
import com.travel.dao.TravelPackageDao;
import com.travel.dao.UserDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.*;
import com.travel.util.PasswordUtil;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Platform-wide administration service for analytics, user CRUD, settings, listings, packages, and bookings. */
public class AdminService {
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern SETTING_KEY_PATTERN = Pattern.compile("^[a-z0-9_.-]{2,100}$");
    private static final Set<String> PROTECTED_SETTING_KEYS = Set.of("site_name", "max_bookings_per_traveler");

    private final UserDao userDao = new UserDao();
    private final ListingDao listingDao = new ListingDao();
    private final TravelPackageDao packageDao = new TravelPackageDao();
    private final BookingDao bookingDao = new BookingDao();
    private final SettingsDao settingsDao = new SettingsDao();
    private final BookingService bookingService = new BookingService();

    public AdminStats computePlatformStats() {
        AdminStats stats = new AdminStats();

        List<User> users = userDao.findAll();
        stats.setTotalUsers(users.size());
        for (User u : users) {
            if (u.getRole() == Role.TRAVELER) stats.setTotalTravelers(stats.getTotalTravelers() + 1);
            else if (u.getRole() == Role.AGENT) stats.setTotalAgents(stats.getTotalAgents() + 1);
            else if (u.getRole() == Role.ADMIN) stats.setTotalAdmins(stats.getTotalAdmins() + 1);
        }

        List<Listing> listings = listingDao.findAll();
        stats.setTotalListings(listings.size());
        for (Listing l : listings) {
            if (l.getStatus() == ListingStatus.PENDING) stats.setPendingListings(stats.getPendingListings() + 1);
            else if (l.getStatus() == ListingStatus.APPROVED) stats.setApprovedListings(stats.getApprovedListings() + 1);
            else if (l.getStatus() == ListingStatus.REJECTED) stats.setRejectedListings(stats.getRejectedListings() + 1);
        }

        stats.setTotalPackages(packageDao.findAllFiltered(null, null).size());

        List<AdminBookingView> bookings = bookingDao.findAllBookingViews(null, null, null);
        stats.setTotalBookings(bookings.size());
        for (AdminBookingView bv : bookings) {
            if (bv.getStatus() == BookingStatus.CONFIRMED) {
                stats.setConfirmedBookings(stats.getConfirmedBookings() + 1);
                stats.setTotalRevenue(round(stats.getTotalRevenue() + bv.getTotalPrice()));
                if (bv.getListingType() == ListingType.HOTEL) {
                    stats.setHotelRevenue(round(stats.getHotelRevenue() + bv.getTotalPrice()));
                } else if (bv.getListingType() == ListingType.FLIGHT) {
                    stats.setFlightRevenue(round(stats.getFlightRevenue() + bv.getTotalPrice()));
                } else if (bv.getListingType() == ListingType.CAR) {
                    stats.setCarRevenue(round(stats.getCarRevenue() + bv.getTotalPrice()));
                }
            } else if (bv.getStatus() == BookingStatus.PENDING) {
                stats.setPendingBookings(stats.getPendingBookings() + 1);
            } else if (bv.getStatus() == BookingStatus.CANCELLED) {
                stats.setCancelledBookings(stats.getCancelledBookings() + 1);
            }
        }
        return stats;
    }

    public List<User> getUsers(String keyword, Role roleFilter, Boolean activeFilter) {
        return userDao.findFiltered(keyword, roleFilter, activeFilter);
    }

    public User getUserById(int userId) throws TravelException {
        if (userId <= 0) throw new InvalidBookingException("Invalid user identifier.");
        User u = userDao.findById(userId);
        if (u == null) throw new InvalidBookingException("User account not found.");
        return u;
    }

    public User createUser(String name, String email, String password, Role role, boolean active) throws TravelException {
        String cleanName = validateName(name);
        String cleanEmail = validateEmail(email);
        if (password == null || password.length() < 6 || password.length() > 128) {
            throw new InvalidBookingException("Password must be between 6 and 128 characters.");
        }
        if (role == null) {
            throw new InvalidBookingException("User role is required.");
        }
        if (userDao.findByEmail(cleanEmail) != null) {
            throw new InvalidBookingException("An account with this email already exists.");
        }

        String hash = PasswordUtil.hashPassword(password);
        User created = instantiateUser(0, cleanName, cleanEmail, hash, role);
        created.setActive(active);
        userDao.save(created);
        return created;
    }

    public User updateUser(int targetUserId, int actingAdminId, String name, String email,
                           Role newRole, boolean active, String optionalPassword) throws TravelException {
        User existing = getUserById(targetUserId);
        if (newRole == null) {
            throw new InvalidBookingException("User role is required.");
        }
        if (targetUserId == actingAdminId && (!active || newRole != Role.ADMIN)) {
            throw new UnauthorizedActionException("You cannot deactivate or demote your own administrator account.");
        }
        if (existing.getRole() == Role.ADMIN && (newRole != Role.ADMIN || !active) && countActiveAdmins() <= 1 && existing.isActive()) {
            throw new UnauthorizedActionException("At least one active administrator account must remain.");
        }

        String cleanName = validateName(name);
        String cleanEmail = validateEmail(email);
        User ownerOfEmail = userDao.findByEmail(cleanEmail);
        if (ownerOfEmail != null && ownerOfEmail.getId() != targetUserId) {
            throw new InvalidBookingException("Another account already uses that email address.");
        }

        String hash = existing.getPasswordHash();
        if (optionalPassword != null && !optionalPassword.isEmpty()) {
            if (optionalPassword.length() < 6 || optionalPassword.length() > 128) {
                throw new InvalidBookingException("New password must be between 6 and 128 characters.");
            }
            hash = PasswordUtil.hashPassword(optionalPassword);
        }

        User updated = instantiateUser(targetUserId, cleanName, cleanEmail, hash, newRole);
        updated.setActive(active);
        userDao.update(updated);
        return userDao.findById(targetUserId);
    }

    public void deleteUser(int targetUserId, int actingAdminId) throws TravelException {
        User target = getUserById(targetUserId);
        if (targetUserId == actingAdminId) {
            throw new UnauthorizedActionException("You cannot delete your own administrator account.");
        }
        if (target.getRole() == Role.ADMIN && target.isActive() && countActiveAdmins() <= 1) {
            throw new UnauthorizedActionException("Cannot delete the last active administrator account.");
        }
        userDao.hardDelete(targetUserId);
    }

    public Map<Integer, String> getUserNamesMap() {
        Map<Integer, String> map = new HashMap<>();
        for (User u : userDao.findAll()) {
            map.put(u.getId(), u.getName());
        }
        return map;
    }

    public void setUserActiveStatus(int targetUserId, int actingAdminId, boolean active) throws TravelException {
        if (targetUserId <= 0) {
            throw new InvalidBookingException("Invalid user identifier.");
        }
        if (targetUserId == actingAdminId && !active) {
            throw new UnauthorizedActionException("You cannot deactivate your own administrator account.");
        }
        User target = userDao.findById(targetUserId);
        if (target == null) {
            throw new InvalidBookingException("User account not found.");
        }
        if (target.getRole() == Role.ADMIN) {
            throw new UnauthorizedActionException("Administrator accounts cannot be deactivated here.");
        }
        userDao.updateActiveStatus(targetUserId, active);
    }

    public List<SystemSetting> getAllSettings() {
        return settingsDao.findAll();
    }

    public void saveSetting(String rawKey, String rawValue) throws TravelException {
        String key = rawKey == null ? "" : rawKey.trim().toLowerCase();
        String value = rawValue == null ? "" : rawValue.trim();

        if (!SETTING_KEY_PATTERN.matcher(key).matches()) {
            throw new InvalidBookingException("Setting key must be 2–100 lowercase characters (a-z, 0-9, _, ., -).");
        }
        if (value.isEmpty() || value.length() > 255) {
            throw new InvalidBookingException("Setting value must be between 1 and 255 characters.");
        }
        if ("max_bookings_per_traveler".equals(key)) {
            try {
                int max = Integer.parseInt(value);
                if (max < 1 || max > 1000) {
                    throw new InvalidBookingException("max_bookings_per_traveler must be between 1 and 1000.");
                }
            } catch (NumberFormatException e) {
                throw new InvalidBookingException("max_bookings_per_traveler must be a valid integer.");
            }
        }
        settingsDao.upsert(key, value);
    }

    public void deleteSetting(String rawKey) throws TravelException {
        String key = rawKey == null ? "" : rawKey.trim().toLowerCase();
        if (key.isEmpty()) {
            throw new InvalidBookingException("Setting key is required.");
        }
        if (PROTECTED_SETTING_KEYS.contains(key)) {
            throw new UnauthorizedActionException("Core system setting '" + key + "' cannot be deleted.");
        }
        if (settingsDao.findByKey(key) == null) {
            throw new InvalidBookingException("Setting not found.");
        }
        settingsDao.deleteByKey(key);
    }

    public List<Listing> getListings(String keyword, ListingType typeFilter, ListingStatus statusFilter) {
        return listingDao.findAllFiltered(keyword, typeFilter, statusFilter);
    }

    public void updateListingApproval(int listingId, ListingStatus status) throws TravelException {
        if (listingId <= 0 || (status != ListingStatus.APPROVED && status != ListingStatus.REJECTED)) {
            throw new InvalidBookingException("Invalid listing approval request.");
        }
        if (listingDao.findById(listingId) == null) {
            throw new InvalidBookingException("Listing not found.");
        }
        listingDao.updateStatus(listingId, status);
    }

    public void deleteListing(int listingId) throws TravelException {
        if (listingId <= 0 || listingDao.findById(listingId) == null) {
            throw new InvalidBookingException("Listing not found.");
        }
        listingDao.delete(listingId);
    }

    public List<TravelPackage> getPackages(String keyword, Boolean activeFilter) {
        return packageDao.findAllFiltered(keyword, activeFilter);
    }

    public void setPackageActiveStatus(int packageId, boolean active) throws TravelException {
        if (packageId <= 0 || packageDao.findById(packageId) == null) {
            throw new InvalidBookingException("Travel package not found.");
        }
        packageDao.updateActiveStatus(packageId, active);
    }

    public void deletePackage(int packageId) throws TravelException {
        if (packageId <= 0 || packageDao.findById(packageId) == null) {
            throw new InvalidBookingException("Travel package not found.");
        }
        packageDao.deleteById(packageId);
    }

    public List<AdminBookingView> getBookings(String keyword, BookingStatus statusFilter, ListingType typeFilter) {
        return bookingDao.findAllBookingViews(keyword, statusFilter, typeFilter);
    }

    public void updateBookingStatus(int bookingId, BookingStatus targetStatus) throws TravelException {
        bookingService.adminUpdateBookingStatus(bookingId, targetStatus);
    }

    public List<AdminActivityItem> getRecentPlatformActivity() {
        List<AdminActivityItem> feed = new ArrayList<>();

        List<AdminBookingView> bookings = bookingDao.findAllBookingViews(null, null, null);
        int bLimit = Math.min(5, bookings.size());
        for (int i = 0; i < bLimit; i++) {
            AdminBookingView b = bookings.get(i);
            feed.add(new AdminActivityItem(
                "BOOKING",
                "Booking #" + b.getBookingId() + " — " + b.getListingTitle(),
                b.getTravelerName() + " booked via " + b.getAgentName() + " (₹" + String.format("%.2f", b.getTotalPrice()) + ")",
                b.getStatus().name(),
                "badge-" + b.getStatus().name().toLowerCase(),
                b.getFormattedBookedAt()
            ));
        }

        List<Listing> pending = listingDao.findByStatus(ListingStatus.PENDING);
        int lLimit = Math.min(3, pending.size());
        for (int i = 0; i < lLimit; i++) {
            Listing l = pending.get(i);
            feed.add(new AdminActivityItem(
                l.getTypeLabel(),
                "Pending Listing #" + l.getId() + " — " + l.getTitle(),
                "Submitted by Agent #" + l.getAgentId() + " (₹" + String.format("%.2f", l.getPrice()) + ")",
                l.getStatus().name(),
                "badge-pending",
                "Awaiting review"
            ));
        }

        List<TravelPackage> packages = packageDao.findAllFiltered(null, null);
        int pLimit = Math.min(2, packages.size());
        for (int i = 0; i < pLimit; i++) {
            TravelPackage p = packages.get(i);
            feed.add(new AdminActivityItem(
                "PACKAGE",
                "Package: " + p.getName(),
                p.getDestination() + " • " + p.getDurationDays() + " days (₹" + String.format("%.2f", p.getPrice()) + ")",
                p.isActive() ? "ACTIVE" : "INACTIVE",
                p.isActive() ? "badge-approved" : "badge-rejected",
                p.getCreatedAt() != null ? p.getCreatedAt().format(TS_FMT) : ""
            ));
        }

        return feed;
    }

    private int countActiveAdmins() {
        return userDao.findActiveByRole(Role.ADMIN).size();
    }

    private String validateName(String raw) throws InvalidBookingException {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new InvalidBookingException("Name must be between 2 and 100 characters.");
        }
        return trimmed;
    }

    private String validateEmail(String raw) throws InvalidBookingException {
        String trimmed = raw == null ? "" : raw.trim().toLowerCase();
        if (trimmed.isEmpty() || trimmed.length() > 100 || !EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new InvalidBookingException("Please provide a valid email address.");
        }
        return trimmed;
    }

    private User instantiateUser(int id, String name, String email, String hash, Role role) {
        switch (role) {
            case ADMIN: return new Admin(id, name, email, hash);
            case AGENT: return new TravelAgent(id, name, email, hash);
            case TRAVELER: return new Traveler(id, name, email, hash);
            default: throw new IllegalArgumentException("Unsupported role: " + role);
        }
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
