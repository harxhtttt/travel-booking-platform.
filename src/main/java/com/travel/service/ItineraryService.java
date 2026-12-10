package com.travel.service;

import com.travel.dao.BookingDao;
import com.travel.dao.ItineraryDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.Booking;
import com.travel.model.BookingStatus;
import com.travel.model.Itinerary;
import com.travel.model.ItineraryActivity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Business logic for custom traveler itineraries, day-wise activities, booking links, and trip cost totals. */
public class ItineraryService {
    private static final int MAX_TRIP_DAYS = 60;
    private static final int MAX_NAME_LEN = 150;
    private static final int MAX_DEST_LEN = 120;
    private static final int MAX_LOCATION_LEN = 150;
    private static final int MAX_DESC_LEN = 500;

    private final ItineraryDao itineraryDao = new ItineraryDao();
    private final BookingDao bookingDao = new BookingDao();

    public Itinerary createItinerary(int travelerId, String name, String destination,
                                     LocalDate startDate, LocalDate endDate, double estimatedBudget) throws TravelException {
        if (travelerId <= 0) {
            throw new UnauthorizedActionException("Valid traveler account required.");
        }
        String cleanName = validateText(name, "Trip name", 2, MAX_NAME_LEN);
        String cleanDest = validateText(destination, "Destination", 2, MAX_DEST_LEN);
        validateDates(startDate, endDate, true);
        validateBudget(estimatedBudget, "Estimated budget");

        Itinerary itinerary = new Itinerary(0, travelerId, cleanName, cleanDest, startDate, endDate, round(estimatedBudget), LocalDateTime.now());
        itineraryDao.save(itinerary);
        return itinerary;
    }

    public Itinerary updateItinerary(int itineraryId, int travelerId, String name, String destination,
                                     LocalDate startDate, LocalDate endDate, double estimatedBudget) throws TravelException {
        Itinerary existing = requireOwnedItinerary(itineraryId, travelerId);
        String cleanName = validateText(name, "Trip name", 2, MAX_NAME_LEN);
        String cleanDest = validateText(destination, "Destination", 2, MAX_DEST_LEN);
        boolean checkNotPast = !startDate.equals(existing.getStartDate());
        validateDates(startDate, endDate, checkNotPast);
        validateBudget(estimatedBudget, "Estimated budget");

        int newDays = (int) (ChronoUnit.DAYS.between(startDate, endDate) + 1);
        List<ItineraryActivity> activities = itineraryDao.findActivitiesByItinerary(itineraryId);
        for (ItineraryActivity act : activities) {
            if (act.getDayNumber() > newDays) {
                throw new InvalidBookingException(
                    "Cannot shorten trip to " + newDays + " day(s) because an activity exists on Day " + act.getDayNumber() + "."
                );
            }
        }

        existing.setName(cleanName);
        existing.setDestination(cleanDest);
        existing.setStartDate(startDate);
        existing.setEndDate(endDate);
        existing.setEstimatedBudget(round(estimatedBudget));
        itineraryDao.update(existing);

        return hydrate(existing);
    }

    public void deleteItinerary(int itineraryId, int travelerId) throws TravelException {
        requireOwnedItinerary(itineraryId, travelerId);
        itineraryDao.delete(itineraryId, travelerId);
    }

    public List<Itinerary> getTravelerItineraries(int travelerId) {
        List<Itinerary> list = itineraryDao.findByTraveler(travelerId);
        for (Itinerary it : list) {
            hydrate(it);
        }
        return list;
    }

    public Itinerary getItinerary(int itineraryId, int travelerId) throws TravelException {
        Itinerary itinerary = requireOwnedItinerary(itineraryId, travelerId);
        return hydrate(itinerary);
    }

    public ItineraryActivity addActivity(int itineraryId, int travelerId, int dayNumber,
                                         LocalTime activityTime, String location, String description,
                                         double estimatedExpense) throws TravelException {
        Itinerary itinerary = requireOwnedItinerary(itineraryId, travelerId);
        int maxDays = itinerary.getTotalDays();
        if (dayNumber < 1 || dayNumber > maxDays) {
            throw new InvalidBookingException("Day number must be between 1 and " + maxDays + ".");
        }
        String cleanLoc = validateText(location, "Activity location", 2, MAX_LOCATION_LEN);
        String cleanDesc = validateText(description, "Activity description", 2, MAX_DESC_LEN);
        validateBudget(estimatedExpense, "Estimated expense");

        ItineraryActivity activity = new ItineraryActivity(0, itineraryId, dayNumber, activityTime, cleanLoc, cleanDesc, round(estimatedExpense));
        itineraryDao.addActivity(activity);
        return activity;
    }

    public void deleteActivity(int itineraryId, int activityId, int travelerId) throws TravelException {
        requireOwnedItinerary(itineraryId, travelerId);
        if (activityId <= 0) {
            throw new InvalidBookingException("Invalid activity identifier.");
        }
        itineraryDao.deleteActivity(activityId, itineraryId);
    }

    public void linkBooking(int itineraryId, int bookingId, int travelerId) throws TravelException {
        requireOwnedItinerary(itineraryId, travelerId);
        if (bookingId <= 0) {
            throw new InvalidBookingException("Invalid booking identifier.");
        }
        Booking booking = bookingDao.findById(bookingId);
        if (booking == null) {
            throw new InvalidBookingException("Booking not found.");
        }
        if (booking.getTravelerId() != travelerId) {
            throw new UnauthorizedActionException("You can only link your own bookings to an itinerary.");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new InvalidBookingException("Cancelled bookings cannot be added to an itinerary.");
        }
        if (itineraryDao.isBookingLinked(itineraryId, bookingId)) {
            throw new InvalidBookingException("This booking is already associated with the selected itinerary.");
        }
        itineraryDao.linkBooking(itineraryId, bookingId);
    }

    public void unlinkBooking(int itineraryId, int bookingId, int travelerId) throws TravelException {
        requireOwnedItinerary(itineraryId, travelerId);
        itineraryDao.unlinkBooking(itineraryId, bookingId);
    }

    public double calculateTotalCost(Itinerary itinerary) {
        return itinerary != null ? itinerary.getTotalEstimatedCost() : 0.0;
    }

    private Itinerary requireOwnedItinerary(int itineraryId, int travelerId) throws TravelException {
        if (itineraryId <= 0) {
            throw new InvalidBookingException("Invalid itinerary identifier.");
        }
        Itinerary itinerary = itineraryDao.findById(itineraryId);
        if (itinerary == null) {
            throw new InvalidBookingException("Itinerary not found.");
        }
        if (itinerary.getTravelerId() != travelerId) {
            throw new UnauthorizedActionException("You are not authorized to access or modify this itinerary.");
        }
        return itinerary;
    }

    private Itinerary hydrate(Itinerary itinerary) {
        itinerary.setActivities(itineraryDao.findActivitiesByItinerary(itinerary.getId()));
        itinerary.setLinkedBookings(itineraryDao.findLinkedBookings(itinerary.getId()));
        return itinerary;
    }

    private void validateDates(LocalDate startDate, LocalDate endDate, boolean rejectPastStart) throws InvalidBookingException {
        if (startDate == null || endDate == null) {
            throw new InvalidBookingException("Trip start date and end date are required.");
        }
        if (rejectPastStart && startDate.isBefore(LocalDate.now())) {
            throw new InvalidBookingException("Trip start date cannot be in the past.");
        }
        if (endDate.isBefore(startDate)) {
            throw new InvalidBookingException("Trip end date cannot be before start date.");
        }
        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (days > MAX_TRIP_DAYS) {
            throw new InvalidBookingException("Trip duration cannot exceed " + MAX_TRIP_DAYS + " days.");
        }
    }

    private void validateBudget(double amount, String label) throws InvalidBookingException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount < 0 || amount > 100_000_000) {
            throw new InvalidBookingException(label + " must be a valid non-negative amount.");
        }
    }

    private String validateText(String raw, String label, int min, int max) throws InvalidBookingException {
        String trimmed = raw == null ? "" : raw.trim();
        if (trimmed.length() < min || trimmed.length() > max) {
            throw new InvalidBookingException(label + " must be between " + min + " and " + max + " characters.");
        }
        return trimmed;
    }

    private double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
