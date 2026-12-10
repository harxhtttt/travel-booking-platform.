package com.travel.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Represents a curated travel package created by a Travel Agent bundling their listings. */
public class TravelPackage {
    private int id;
    private int agentId;
    private String name;
    private String destination;
    private String description;
    private int durationDays;
    private double price;
    private boolean active = true;
    private LocalDateTime createdAt;
    private List<Listing> includedListings = new ArrayList<>();

    public TravelPackage() {}

    public TravelPackage(int id, int agentId, String name, String destination, String description,
                         int durationDays, double price, boolean active, LocalDateTime createdAt) {
        this.id = id;
        this.agentId = agentId;
        this.name = name;
        this.destination = destination;
        this.description = description;
        this.durationDays = durationDays;
        this.price = price;
        this.active = active;
        this.createdAt = createdAt;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getAgentId() { return agentId; }
    public void setAgentId(int agentId) { this.agentId = agentId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int durationDays) { this.durationDays = durationDays; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public List<Listing> getIncludedListings() { return includedListings; }
    public void setIncludedListings(List<Listing> includedListings) {
        this.includedListings = includedListings != null ? includedListings : new ArrayList<>();
    }

    public Set<Integer> getIncludedListingIds() {
        Set<Integer> ids = new HashSet<>();
        for (Listing l : includedListings) {
            ids.add(l.getId());
        }
        return ids;
    }
}
