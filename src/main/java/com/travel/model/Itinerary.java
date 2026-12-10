package com.travel.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Represents a personalized travel itinerary with day-wise activities and linked bookings. */
public class Itinerary {
    private static final DateTimeFormatter DATE_DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private int id;
    private int travelerId;
    private String name;
    private String destination;
    private LocalDate startDate;
    private LocalDate endDate;
    private double estimatedBudget;
    private LocalDateTime createdAt;

    private List<ItineraryActivity> activities = new ArrayList<>();
    private List<Booking> linkedBookings = new ArrayList<>();

    public Itinerary() {}

    public Itinerary(int id, int travelerId, String name, String destination,
                     LocalDate startDate, LocalDate endDate, double estimatedBudget, LocalDateTime createdAt) {
        this.id = id;
        this.travelerId = travelerId;
        this.name = name;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.estimatedBudget = estimatedBudget;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTravelerId() { return travelerId; }
    public void setTravelerId(int travelerId) { this.travelerId = travelerId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public double getEstimatedBudget() { return estimatedBudget; }
    public void setEstimatedBudget(double estimatedBudget) { this.estimatedBudget = estimatedBudget; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<ItineraryActivity> getActivities() { return activities; }
    public void setActivities(List<ItineraryActivity> activities) {
        this.activities = activities != null ? activities : new ArrayList<>();
    }

    public List<Booking> getLinkedBookings() { return linkedBookings; }
    public void setLinkedBookings(List<Booking> linkedBookings) {
        this.linkedBookings = linkedBookings != null ? linkedBookings : new ArrayList<>();
    }

    public int getTotalDays() {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return 1;
        }
        return (int) (ChronoUnit.DAYS.between(startDate, endDate) + 1);
    }

    public List<Integer> getDayList() {
        int total = getTotalDays();
        List<Integer> days = new ArrayList<>(total);
        for (int i = 1; i <= total; i++) {
            days.add(i);
        }
        return days;
    }

    public Map<Integer, String> getDayDateMap() {
        Map<Integer, String> map = new HashMap<>();
        int total = getTotalDays();
        for (int i = 1; i <= total; i++) {
            if (startDate != null) {
                map.put(i, startDate.plusDays(i - 1).format(DATE_DISPLAY_FMT));
            } else {
                map.put(i, "Day " + i);
            }
        }
        return map;
    }

    public Map<Integer, List<ItineraryActivity>> getActivitiesByDay() {
        Map<Integer, List<ItineraryActivity>> map = new HashMap<>();
        for (int day : getDayList()) {
            map.put(day, new ArrayList<>());
        }
        for (ItineraryActivity activity : activities) {
            map.computeIfAbsent(activity.getDayNumber(), k -> new ArrayList<>()).add(activity);
        }
        return map;
    }

    public Map<Integer, List<Booking>> getBookingsByDay() {
        Map<Integer, List<Booking>> map = new HashMap<>();
        for (int day : getDayList()) {
            map.put(day, new ArrayList<>());
        }
        if (startDate == null) return map;

        for (Booking booking : getDistinctActiveBookings()) {
            if (booking.getStartDate() == null || booking.getEndDate() == null) continue;
            for (int day : getDayList()) {
                LocalDate dayDate = startDate.plusDays(day - 1);
                if (!dayDate.isBefore(booking.getStartDate()) && !dayDate.isAfter(booking.getEndDate())) {
                    map.get(day).add(booking);
                }
            }
        }
        return map;
    }

    public Set<Integer> getLinkedBookingIds() {
        Set<Integer> ids = new HashSet<>();
        for (Booking b : linkedBookings) {
            ids.add(b.getId());
        }
        return ids;
    }

    /** Sums distinct active (non-cancelled) linked bookings without double-counting. */
    public double getBookingsCost() {
        double total = 0.0;
        for (Booking b : getDistinctActiveBookings()) {
            total += b.getTotalPrice();
        }
        return roundCurrency(total);
    }

    public double getActivitiesCost() {
        double total = 0.0;
        for (ItineraryActivity a : activities) {
            total += a.getEstimatedExpense();
        }
        return roundCurrency(total);
    }

    public double getTotalEstimatedCost() {
        return roundCurrency(getBookingsCost() + getActivitiesCost());
    }

    public double getRemainingBudget() {
        return roundCurrency(estimatedBudget - getTotalEstimatedCost());
    }

    public boolean isOverBudget() {
        return getTotalEstimatedCost() > estimatedBudget && estimatedBudget > 0;
    }

    private List<Booking> getDistinctActiveBookings() {
        List<Booking> distinct = new ArrayList<>();
        Set<Integer> seenIds = new HashSet<>();
        for (Booking b : linkedBookings) {
            if (b != null && b.getStatus() != BookingStatus.CANCELLED && seenIds.add(b.getId())) {
                distinct.add(b);
            }
        }
        return distinct;
    }

    private double roundCurrency(double amount) {
        return Math.round(amount * 100.0) / 100.0;
    }
}
