package com.travel.model;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Represents a day-wise planned activity inside a traveler's itinerary. */
public class ItineraryActivity {
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a");

    private int id;
    private int itineraryId;
    private int dayNumber;
    private LocalTime activityTime;
    private String location;
    private String description;
    private double estimatedExpense;

    public ItineraryActivity() {}

    public ItineraryActivity(int id, int itineraryId, int dayNumber, LocalTime activityTime,
                             String location, String description, double estimatedExpense) {
        this.id = id;
        this.itineraryId = itineraryId;
        this.dayNumber = dayNumber;
        this.activityTime = activityTime;
        this.location = location;
        this.description = description;
        this.estimatedExpense = estimatedExpense;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getItineraryId() { return itineraryId; }
    public void setItineraryId(int itineraryId) { this.itineraryId = itineraryId; }
    public int getDayNumber() { return dayNumber; }
    public void setDayNumber(int dayNumber) { this.dayNumber = dayNumber; }
    public LocalTime getActivityTime() { return activityTime; }
    public void setActivityTime(LocalTime activityTime) { this.activityTime = activityTime; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getEstimatedExpense() { return estimatedExpense; }
    public void setEstimatedExpense(double estimatedExpense) { this.estimatedExpense = estimatedExpense; }

    public String getFormattedTime() {
        return activityTime != null ? activityTime.format(TIME_FMT) : "All Day";
    }
}
