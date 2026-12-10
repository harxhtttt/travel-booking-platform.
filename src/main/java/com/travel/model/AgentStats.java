package com.travel.model;

/** Aggregated booking, revenue, and service-breakdown metrics for a Travel Agent. */
public class AgentStats {
    private int totalBookings;
    private int confirmedBookings;
    private int pendingBookings;
    private int cancelledBookings;
    private double totalRevenue;
    private int totalListings;
    private int totalPackages;

    private int hotelBookings;
    private int flightBookings;
    private int carBookings;
    private double hotelRevenue;
    private double flightRevenue;
    private double carRevenue;

    public int getTotalBookings() { return totalBookings; }
    public void setTotalBookings(int totalBookings) { this.totalBookings = totalBookings; }
    public int getConfirmedBookings() { return confirmedBookings; }
    public void setConfirmedBookings(int confirmedBookings) { this.confirmedBookings = confirmedBookings; }
    public int getPendingBookings() { return pendingBookings; }
    public void setPendingBookings(int pendingBookings) { this.pendingBookings = pendingBookings; }
    public int getCancelledBookings() { return cancelledBookings; }
    public void setCancelledBookings(int cancelledBookings) { this.cancelledBookings = cancelledBookings; }
    public double getTotalRevenue() { return totalRevenue; }
    public void setTotalRevenue(double totalRevenue) { this.totalRevenue = totalRevenue; }
    public int getTotalListings() { return totalListings; }
    public void setTotalListings(int totalListings) { this.totalListings = totalListings; }
    public int getTotalPackages() { return totalPackages; }
    public void setTotalPackages(int totalPackages) { this.totalPackages = totalPackages; }

    public int getHotelBookings() { return hotelBookings; }
    public void setHotelBookings(int hotelBookings) { this.hotelBookings = hotelBookings; }
    public int getFlightBookings() { return flightBookings; }
    public void setFlightBookings(int flightBookings) { this.flightBookings = flightBookings; }
    public int getCarBookings() { return carBookings; }
    public void setCarBookings(int carBookings) { this.carBookings = carBookings; }
    public double getHotelRevenue() { return hotelRevenue; }
    public void setHotelRevenue(double hotelRevenue) { this.hotelRevenue = hotelRevenue; }
    public double getFlightRevenue() { return flightRevenue; }
    public void setFlightRevenue(double flightRevenue) { this.flightRevenue = flightRevenue; }
    public double getCarRevenue() { return carRevenue; }
    public void setCarRevenue(double carRevenue) { this.carRevenue = carRevenue; }
}
