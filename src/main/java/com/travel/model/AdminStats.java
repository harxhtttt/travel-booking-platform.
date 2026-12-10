package com.travel.model;

/** Aggregated platform-wide KPIs and revenue breakdown for the Admin Dashboard. */
public class AdminStats {
    private int totalUsers;
    private int totalTravelers;
    private int totalAgents;
    private int totalAdmins;

    private int totalListings;
    private int pendingListings;
    private int approvedListings;
    private int rejectedListings;
    private int totalPackages;

    private int totalBookings;
    private int confirmedBookings;
    private int pendingBookings;
    private int cancelledBookings;

    private double totalRevenue;
    private double hotelRevenue;
    private double flightRevenue;
    private double carRevenue;

    public int getTotalUsers() { return totalUsers; }
    public void setTotalUsers(int totalUsers) { this.totalUsers = totalUsers; }
    public int getTotalTravelers() { return totalTravelers; }
    public void setTotalTravelers(int totalTravelers) { this.totalTravelers = totalTravelers; }
    public int getTotalAgents() { return totalAgents; }
    public void setTotalAgents(int totalAgents) { this.totalAgents = totalAgents; }
    public int getTotalAdmins() { return totalAdmins; }
    public void setTotalAdmins(int totalAdmins) { this.totalAdmins = totalAdmins; }

    public int getTotalListings() { return totalListings; }
    public void setTotalListings(int totalListings) { this.totalListings = totalListings; }
    public int getPendingListings() { return pendingListings; }
    public void setPendingListings(int pendingListings) { this.pendingListings = pendingListings; }
    public int getApprovedListings() { return approvedListings; }
    public void setApprovedListings(int approvedListings) { this.approvedListings = approvedListings; }
    public int getRejectedListings() { return rejectedListings; }
    public void setRejectedListings(int rejectedListings) { this.rejectedListings = rejectedListings; }
    public int getTotalPackages() { return totalPackages; }
    public void setTotalPackages(int totalPackages) { this.totalPackages = totalPackages; }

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
    public double getHotelRevenue() { return hotelRevenue; }
    public void setHotelRevenue(double hotelRevenue) { this.hotelRevenue = hotelRevenue; }
    public double getFlightRevenue() { return flightRevenue; }
    public void setFlightRevenue(double flightRevenue) { this.flightRevenue = flightRevenue; }
    public double getCarRevenue() { return carRevenue; }
    public void setCarRevenue(double carRevenue) { this.carRevenue = carRevenue; }
}
