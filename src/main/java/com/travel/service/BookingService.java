package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.dao.SettingsDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.NoAvailabilityException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.*;
import com.travel.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Manages booking creation, price calculation, and cancellation with single-connection JDBC transactions. */
public class BookingService {
    private static final ExecutorService CONFIRMATION_EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "booking-confirmation-worker");
        thread.setDaemon(true);
        return thread;
    });

    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final SettingsDao settingsDao = new SettingsDao();

    public void book(int travelerId, int listingId, LocalDate startDate, LocalDate endDate) throws TravelException {
        validateBasicBookingInput(travelerId, listingId, startDate, endDate);

        // Run booking creation inside one JDBC transaction using row locking
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Row lock on listing prevents overselling under concurrent requests
                Listing listing = listingDao.findByIdForUpdate(listingId, conn);
                if (listing == null || listing.getStatus() != ListingStatus.APPROVED || listing.getAvailableCount() <= 0) {
                    throw new NoAvailabilityException("Listing is not available for booking.");
                }
                double totalPrice = validateListingDatesAndComputePrice(listing, startDate, endDate);

                // Prevent duplicate overlapping bookings and check admin-configured max limit
                if (bookingDao.hasOverlappingActiveBooking(travelerId, listingId, startDate, endDate, conn)) {
                    throw new InvalidBookingException("You already have an active booking for these dates.");
                }
                int maxBookings = getMaxBookingsLimit();
                if (maxBookings > 0 && bookingDao.countActiveBookingsByTraveler(travelerId, conn) >= maxBookings) {
                    throw new InvalidBookingException("Maximum active bookings limit (" + maxBookings + ") reached for your account.");
                }

                listing.book(travelerId);
                listingDao.decreaseAvailability(listingId, conn);

                Booking booking = new Booking(
                    0, travelerId, listingId, BookingStatus.CONFIRMED,
                    startDate, endDate, totalPrice, LocalDateTime.now()
                );
                bookingDao.save(booking, conn);

                conn.commit();
                sendConfirmationAsync(booking);
            } catch (TravelException e) {
                // Roll back the transaction if validation or booking fails
                rollbackQuietly(conn);
                throw e;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(conn);
                throw new TravelException("Booking failed due to DB error", e);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new TravelException("Database error during booking", e);
        }
    }

    public double calculateTotalPrice(Listing listing, LocalDate startDate, LocalDate endDate) throws InvalidBookingException {
        if (listing == null || startDate == null || endDate == null) {
            throw new InvalidBookingException("Listing and booking dates are required.");
        }
        return validateListingDatesAndComputePrice(listing, startDate, endDate);
    }

    public java.util.List<AgentBookingView> getAgentBookings(int agentId, String keyword, BookingStatus status, ListingType type) {
        return bookingDao.findAgentBookingViews(agentId, keyword, status, type);
    }

    public AgentStats computeAgentStats(int agentId, int totalListings, int totalPackages) {
        java.util.List<AgentBookingView> allBookings = bookingDao.findAgentBookingViews(agentId, null, null, null);
        AgentStats stats = new AgentStats();
        stats.setTotalListings(totalListings);
        stats.setTotalPackages(totalPackages);
        stats.setTotalBookings(allBookings.size());

        for (AgentBookingView bv : allBookings) {
            if (bv.getStatus() == BookingStatus.CONFIRMED) {
                stats.setConfirmedBookings(stats.getConfirmedBookings() + 1);
                stats.setTotalRevenue(Math.round((stats.getTotalRevenue() + bv.getTotalPrice()) * 100.0) / 100.0);
                if (bv.getListingType() == ListingType.HOTEL) {
                    stats.setHotelRevenue(Math.round((stats.getHotelRevenue() + bv.getTotalPrice()) * 100.0) / 100.0);
                } else if (bv.getListingType() == ListingType.FLIGHT) {
                    stats.setFlightRevenue(Math.round((stats.getFlightRevenue() + bv.getTotalPrice()) * 100.0) / 100.0);
                } else if (bv.getListingType() == ListingType.CAR) {
                    stats.setCarRevenue(Math.round((stats.getCarRevenue() + bv.getTotalPrice()) * 100.0) / 100.0);
                }
            } else if (bv.getStatus() == BookingStatus.PENDING) {
                stats.setPendingBookings(stats.getPendingBookings() + 1);
            } else if (bv.getStatus() == BookingStatus.CANCELLED) {
                stats.setCancelledBookings(stats.getCancelledBookings() + 1);
            }

            if (bv.getListingType() == ListingType.HOTEL) {
                stats.setHotelBookings(stats.getHotelBookings() + 1);
            } else if (bv.getListingType() == ListingType.FLIGHT) {
                stats.setFlightBookings(stats.getFlightBookings() + 1);
            } else if (bv.getListingType() == ListingType.CAR) {
                stats.setCarBookings(stats.getCarBookings() + 1);
            }
        }
        return stats;
    }

    /** Allows a Travel Agent to confirm or cancel bookings belonging strictly to their own listings. */
    public void agentUpdateBookingStatus(int bookingId, int agentId, BookingStatus targetStatus) throws TravelException {
        if (agentId <= 0) {
            throw new InvalidBookingException("Invalid agent identifier.");
        }
        updateBookingStatusInternal(bookingId, agentId, targetStatus);
    }

    /** Allows an Admin to confirm or cancel any platform booking within a single ACID transaction. */
    public void adminUpdateBookingStatus(int bookingId, BookingStatus targetStatus) throws TravelException {
        updateBookingStatusInternal(bookingId, null, targetStatus);
    }

    private void updateBookingStatusInternal(int bookingId, Integer requiredAgentId, BookingStatus targetStatus) throws TravelException {
        if (bookingId <= 0 || targetStatus == null) {
            throw new InvalidBookingException("Invalid booking status update request.");
        }
        if (targetStatus != BookingStatus.CONFIRMED && targetStatus != BookingStatus.CANCELLED) {
            throw new InvalidBookingException("Unsupported booking status transition.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Booking booking = bookingDao.findByIdForUpdate(bookingId, conn);
                if (booking == null) {
                    throw new InvalidBookingException("Booking not found.");
                }
                Listing listing = listingDao.findByIdForUpdate(booking.getListingId(), conn);
                if (listing == null) {
                    throw new InvalidBookingException("Associated listing not found.");
                }
                if (requiredAgentId != null && listing.getAgentId() != requiredAgentId) {
                    throw new UnauthorizedActionException("You are not authorized to manage bookings for another agent's listing.");
                }

                if (targetStatus == BookingStatus.CANCELLED) {
                    if (booking.getStatus() == BookingStatus.CANCELLED) {
                        throw new InvalidBookingException("Booking is already cancelled.");
                    }
                    validateNotPastFlight(listing, "Cannot cancel a flight booking after departure.");
                    bookingDao.updateStatus(bookingId, BookingStatus.CANCELLED, conn);
                    listingDao.increaseAvailability(listing.getId(), conn);
                } else {
                    if (booking.getStatus() != BookingStatus.PENDING) {
                        throw new InvalidBookingException("Only pending bookings can be confirmed.");
                    }
                    bookingDao.updateStatus(bookingId, BookingStatus.CONFIRMED, conn);
                }

                conn.commit();
            } catch (TravelException e) {
                rollbackQuietly(conn);
                throw e;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(conn);
                throw new TravelException("Failed to update booking status", e);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new TravelException("Database error updating booking status", e);
        }
    }

    public void cancel(int bookingId, int travelerId) throws TravelException {
        if (bookingId <= 0 || travelerId <= 0) {
            throw new InvalidBookingException("Invalid booking or traveler identifier.");
        }

        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Lock booking row so concurrent cancel calls cannot double-restore availability
                Booking booking = bookingDao.findByIdForUpdate(bookingId, conn);
                if (booking == null) {
                    throw new InvalidBookingException("Booking not found.");
                }
                if (booking.getTravelerId() != travelerId) {
                    throw new UnauthorizedActionException("You are not authorized to cancel this booking.");
                }
                if (booking.getStatus() == BookingStatus.CANCELLED) {
                    throw new InvalidBookingException("Booking is already cancelled.");
                }

                Listing bookedListing = listingDao.findByIdForUpdate(booking.getListingId(), conn);
                validateNotPastFlight(bookedListing, "Cannot cancel a flight that has already departed.");

                // Update booking status and restore listing availability in the same transaction
                bookingDao.updateStatus(bookingId, BookingStatus.CANCELLED, conn);
                listingDao.increaseAvailability(booking.getListingId(), conn);

                conn.commit();
            } catch (TravelException e) {
                rollbackQuietly(conn);
                throw e;
            } catch (SQLException | RuntimeException e) {
                rollbackQuietly(conn);
                throw new TravelException("Cancellation failed due to DB error", e);
            } finally {
                resetAutoCommitQuietly(conn);
            }
        } catch (SQLException e) {
            throw new TravelException("Database error during cancellation", e);
        }
    }

    private void validateBasicBookingInput(int travelerId, int listingId, LocalDate startDate, LocalDate endDate) throws InvalidBookingException {
        if (travelerId <= 0 || listingId <= 0) {
            throw new InvalidBookingException("Invalid traveler or listing identifier.");
        }
        if (startDate == null || endDate == null || startDate.isBefore(LocalDate.now()) || endDate.isBefore(startDate)) {
            throw new InvalidBookingException("Invalid booking dates provided.");
        }
    }

    private double validateListingDatesAndComputePrice(Listing listing, LocalDate startDate, LocalDate endDate) throws InvalidBookingException {
        if (listing instanceof HotelListing) {
            if (!endDate.isAfter(startDate)) {
                throw new InvalidBookingException("Check-out date must be after check-in date.");
            }
            long nights = ChronoUnit.DAYS.between(startDate, endDate);
            return Math.round(nights * listing.getPrice() * 100.0) / 100.0;
        }
        if (listing instanceof CarListing car) {
            if (!endDate.isAfter(startDate)) {
                throw new InvalidBookingException("Return date must be after pickup date.");
            }
            return car.calculateTotalPrice(startDate, endDate);
        }
        if (listing instanceof FlightListing flight) {
            if (flight.getDepartureTime() == null || flight.getDepartureTime().isBefore(LocalDateTime.now())) {
                throw new InvalidBookingException("Cannot book a flight that has already departed.");
            }
            if (flight.getArrivalTime() != null && !flight.getArrivalTime().isAfter(flight.getDepartureTime())) {
                throw new InvalidBookingException("Flight arrival time must be after departure time.");
            }
            return Math.round(flight.getPrice() * 100.0) / 100.0;
        }
        long days = Math.max(1, ChronoUnit.DAYS.between(startDate, endDate));
        return Math.round(days * listing.getPrice() * 100.0) / 100.0;
    }

    private int getMaxBookingsLimit() {
        SystemSetting setting = settingsDao.findByKey("max_bookings_per_traveler");
        if (setting == null || setting.getSettingValue() == null) return 0;
        try {
            int val = Integer.parseInt(setting.getSettingValue().trim());
            return Math.max(0, val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void validateNotPastFlight(Listing listing, String message) throws InvalidBookingException {
        if (listing instanceof FlightListing flight
                && flight.getDepartureTime() != null
                && flight.getDepartureTime().isBefore(LocalDateTime.now())) {
            throw new InvalidBookingException(message);
        }
    }

    private void rollbackQuietly(Connection conn) {
        try {
            if (conn != null) conn.rollback();
        } catch (SQLException ignored) {
        }
    }

    private void resetAutoCommitQuietly(Connection conn) {
        try {
            if (conn != null) conn.setAutoCommit(true);
        } catch (SQLException ignored) {
        }
    }

    private void sendConfirmationAsync(Booking booking) {
        // Simulate sending booking confirmation on a background daemon thread
        CONFIRMATION_EXECUTOR.submit(() ->
            System.out.println("Async Task: Sending confirmation email for Booking ID " + booking.getId())
        );
    }
}
