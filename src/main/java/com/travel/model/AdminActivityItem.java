package com.travel.model;

/** Represents a recent platform activity item shown on the Admin Overview feed. */
public class AdminActivityItem {
    private final String category;
    private final String title;
    private final String details;
    private final String status;
    private final String badgeClass;
    private final String timestamp;

    public AdminActivityItem(String category, String title, String details, String status, String badgeClass, String timestamp) {
        this.category = category;
        this.title = title;
        this.details = details;
        this.status = status;
        this.badgeClass = badgeClass;
        this.timestamp = timestamp;
    }

    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDetails() { return details; }
    public String getStatus() { return status; }
    public String getBadgeClass() { return badgeClass; }
    public String getTimestamp() { return timestamp; }
}
