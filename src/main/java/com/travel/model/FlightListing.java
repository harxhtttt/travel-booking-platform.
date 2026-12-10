package com.travel.model;

import com.travel.exception.NoAvailabilityException;
import com.travel.exception.TravelException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Represents a flight listing with airline, route, schedule, and seat availability. */
public class FlightListing extends Listing {
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private String airlineName;
    private String flightNumber;
    private String origin;
    private String destination;
    private LocalDateTime departureTime;
    private LocalDateTime arrivalTime;

    public FlightListing() {}

    public FlightListing(int id, int agentId, String title, double price, int availableCount, ListingStatus status,
                         String origin, String destination, LocalDateTime departureTime) {
        this(id, agentId, title, price, availableCount, status, "", "", origin, destination, departureTime, null);
    }

    public FlightListing(int id, int agentId, String title, double price, int availableCount, ListingStatus status,
                         String airlineName, String flightNumber, String origin, String destination,
                         LocalDateTime departureTime, LocalDateTime arrivalTime) {
        super(id, agentId, title, price, availableCount, status);
        this.airlineName = airlineName;
        this.flightNumber = flightNumber;
        this.origin = origin;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
    }

    public String getAirlineName() { return airlineName; }
    public void setAirlineName(String airlineName) { this.airlineName = airlineName; }
    public String getFlightNumber() { return flightNumber; }
    public void setFlightNumber(String flightNumber) { this.flightNumber = flightNumber; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public LocalDateTime getDepartureTime() { return departureTime; }
    public void setDepartureTime(LocalDateTime departureTime) { this.departureTime = departureTime; }
    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(LocalDateTime arrivalTime) { this.arrivalTime = arrivalTime; }

    public String getFormattedDepartureTime() {
        return departureTime != null ? departureTime.format(DISPLAY_FMT) : "N/A";
    }

    public String getFormattedArrivalTime() {
        return arrivalTime != null ? arrivalTime.format(DISPLAY_FMT) : "N/A";
    }

    @Override
    public boolean checkAvailability() {
        return getAvailableCount() > 0 && getStatus() == ListingStatus.APPROVED;
    }

    @Override
    public boolean book(int travelerId) throws TravelException {
        if (!checkAvailability()) throw new NoAvailabilityException("Flight is fully booked or unavailable.");
        setAvailableCount(getAvailableCount() - 1);
        return true;
    }

    @Override
    public String toString() {
        return super.toString() + " Flight{airline=" + airlineName + ", flightNo=" + flightNumber
            + ", from=" + origin + ", to=" + destination + "}";
    }
}
