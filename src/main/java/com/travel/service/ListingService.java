package com.travel.service;

import com.travel.dao.ListingDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.Listing;
import com.travel.model.ListingStatus;
import com.travel.model.ListingType;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Listing search, filtering, and agent ownership management service. */
public class ListingService {
    private static final int MAX_TITLE_LEN = 150;
    private static final int MAX_AVAILABILITY = 10000;

    private final ListingDao listingDao = new ListingDao();

    public List<Listing> searchApproved(ListingType type, String keyword) {
        return listingDao.searchApproved(type, keyword);
    }

    public Map<ListingType, List<Listing>> groupByType() {
        List<Listing> all = listingDao.findAll();
        return all.stream().collect(Collectors.groupingBy(this::getType));
    }

    public List<Listing> getAgentListings(int agentId, String keyword, ListingType type, ListingStatus status) {
        return listingDao.findByAgentFiltered(agentId, keyword, type, status);
    }

    public void updateAgentListing(int listingId, int agentId, String rawTitle, double price, int availableCount) throws TravelException {
        Listing existing = requireOwnedListing(listingId, agentId);

        String title = rawTitle == null ? "" : rawTitle.trim();
        if (title.length() < 2 || title.length() > MAX_TITLE_LEN) {
            throw new InvalidBookingException("Title must be between 2 and " + MAX_TITLE_LEN + " characters.");
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 10_000_000) {
            throw new InvalidBookingException("Price must be a valid positive INR amount.");
        }
        if (availableCount < 0 || availableCount > MAX_AVAILABILITY) {
            throw new InvalidBookingException("Availability must be between 0 and " + MAX_AVAILABILITY + ".");
        }

        listingDao.updateAgentFields(existing.getId(), agentId, title, Math.round(price * 100.0) / 100.0, availableCount);
    }

    public void deleteAgentListing(int listingId, int agentId) throws TravelException {
        requireOwnedListing(listingId, agentId);
        listingDao.deleteByAgent(listingId, agentId);
    }

    private Listing requireOwnedListing(int listingId, int agentId) throws TravelException {
        if (listingId <= 0) {
            throw new InvalidBookingException("Invalid listing identifier.");
        }
        Listing listing = listingDao.findById(listingId);
        if (listing == null) {
            throw new InvalidBookingException("Listing not found.");
        }
        if (listing.getAgentId() != agentId) {
            throw new UnauthorizedActionException("You are not authorized to modify or delete another agent's listing.");
        }
        return listing;
    }

    private ListingType getType(Listing listing) {
        if (listing instanceof com.travel.model.FlightListing) return ListingType.FLIGHT;
        if (listing instanceof com.travel.model.HotelListing) return ListingType.HOTEL;
        return ListingType.CAR;
    }
}
