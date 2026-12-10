package com.travel.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Platform-wide booking view including traveler, agent, and listing details for Admin oversight. */
public class AdminBookingView {
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final int bookingId;
    private final int travelerId;
    private final String travelerName;
    private final String travelerEmail;
    private final int agentId;
    private final String agentName;
    private final int listingId;
    private final String listingTitle;
    private final ListingType listingType;
    private final BookingStatus status;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final double totalPrice;
    private final LocalDateTime bookedAt;

    public AdminBookingView(int bookingId, int travelerId, String travelerName, String travelerEmail,
                            int agentId, String agentName, int listingId, String listingTitle,
                            ListingType listingType, BookingStatus status, LocalDate startDate,
                            LocalDate endDate, double totalPrice, LocalDateTime bookedAt) {
        this.bookingId = bookingId;
        this.travelerId = travelerId;
        this.travelerName = travelerName;
        this.travelerEmail = travelerEmail;
        this.agentId = agentId;
        this.agentName = agentName;
        this.listingId = listingId;
        this.listingTitle = listingTitle;
        this.listingType = listingType;
        this.status = status;
        this.startDate = startDate;
        this.endDate = endDate;
        this.totalPrice = totalPrice;
        this.bookedAt = bookedAt;
    }

    public int getBookingId() { return bookingId; }
    public int getTravelerId() { return travelerId; }
    public String getTravelerName() { return travelerName; }
    public String getTravelerEmail() { return travelerEmail; }
    public int getAgentId() { return agentId; }
    public String getAgentName() { return agentName; }
    public int getListingId() { return listingId; }
    public String getListingTitle() { return listingTitle; }
    public ListingType getListingType() { return listingType; }
    public BookingStatus getStatus() { return status; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public double getTotalPrice() { return totalPrice; }
    public LocalDateTime getBookedAt() { return bookedAt; }

    public String getFormattedBookedAt() {
        return bookedAt != null ? bookedAt.format(TS_FMT) : "";
    }
}
