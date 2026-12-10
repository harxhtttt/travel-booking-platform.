package com.travel.service;

import com.travel.dao.ListingDao;
import com.travel.dao.TravelPackageDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.Listing;
import com.travel.model.TravelPackage;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Business logic and ownership checks for agent-curated travel packages. */
public class TravelPackageService {
    private static final int MAX_NAME_LEN = 150;
    private static final int MAX_DEST_LEN = 120;
    private static final int MAX_DESC_LEN = 600;
    private static final int MAX_DURATION_DAYS = 90;

    private final TravelPackageDao packageDao = new TravelPackageDao();
    private final ListingDao listingDao = new ListingDao();

    public TravelPackage createPackage(int agentId, String name, String destination, String description,
                                       int durationDays, double price, boolean active,
                                       List<Integer> listingIds) throws TravelException {
        if (agentId <= 0) {
            throw new UnauthorizedActionException("Valid travel agent account required.");
        }
        String cleanName = validateText(name, "Package name", 2, MAX_NAME_LEN);
        String cleanDest = validateText(destination, "Destination", 2, MAX_DEST_LEN);
        String cleanDesc = validateText(description, "Description", 5, MAX_DESC_LEN);
        validateDurationAndPrice(durationDays, price);
        List<Integer> validatedListings = validateOwnedListings(agentId, listingIds);

        TravelPackage pkg = new TravelPackage(
            0, agentId, cleanName, cleanDest, cleanDesc, durationDays, round(price), active, LocalDateTime.now()
        );
        packageDao.save(pkg, validatedListings);
        return packageDao.findById(pkg.getId());
    }

    public TravelPackage updatePackage(int packageId, int agentId, String name, String destination, String description,
                                       int durationDays, double price, boolean active,
                                       List<Integer> listingIds) throws TravelException {
        TravelPackage existing = requireOwnedPackage(packageId, agentId);
        String cleanName = validateText(name, "Package name", 2, MAX_NAME_LEN);
        String cleanDest = validateText(destination, "Destination", 2, MAX_DEST_LEN);
        String cleanDesc = validateText(description, "Description", 5, MAX_DESC_LEN);
        validateDurationAndPrice(durationDays, price);
        List<Integer> validatedListings = validateOwnedListings(agentId, listingIds);

        existing.setName(cleanName);
        existing.setDestination(cleanDest);
        existing.setDescription(cleanDesc);
        existing.setDurationDays(durationDays);
        existing.setPrice(round(price));
        existing.setActive(active);

        packageDao.update(existing, validatedListings);
        return packageDao.findById(packageId);
    }

    public void deletePackage(int packageId, int agentId) throws TravelException {
        requireOwnedPackage(packageId, agentId);
        packageDao.delete(packageId, agentId);
    }

    public List<TravelPackage> getAgentPackages(int agentId, String keyword, Boolean activeFilter) {
        return packageDao.findByAgentFiltered(agentId, keyword, activeFilter);
    }

    public TravelPackage getPackageForAgent(int packageId, int agentId) throws TravelException {
        return requireOwnedPackage(packageId, agentId);
    }

    private TravelPackage requireOwnedPackage(int packageId, int agentId) throws TravelException {
        if (packageId <= 0) {
            throw new InvalidBookingException("Invalid package identifier.");
        }
        TravelPackage pkg = packageDao.findById(packageId);
        if (pkg == null) {
            throw new InvalidBookingException("Travel package not found.");
        }
        if (pkg.getAgentId() != agentId) {
            throw new UnauthorizedActionException("You are not authorized to manage this travel package.");
        }
        return pkg;
    }

    private List<Integer> validateOwnedListings(int agentId, List<Integer> listingIds) throws TravelException {
        if (listingIds == null || listingIds.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Integer> unique = new LinkedHashSet<>();
        for (Integer lid : listingIds) {
            if (lid == null || lid <= 0) continue;
            Listing listing = listingDao.findById(lid);
            if (listing == null) {
                throw new InvalidBookingException("Selected listing #" + lid + " does not exist.");
            }
            if (listing.getAgentId() != agentId) {
                throw new UnauthorizedActionException("You can only include your own listings in a travel package.");
            }
            unique.add(lid);
        }
        return new ArrayList<>(unique);
    }

    private void validateDurationAndPrice(int durationDays, double price) throws InvalidBookingException {
        if (durationDays < 1 || durationDays > MAX_DURATION_DAYS) {
            throw new InvalidBookingException("Duration must be between 1 and " + MAX_DURATION_DAYS + " days.");
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 10_000_000) {
            throw new InvalidBookingException("Package price must be a valid positive INR amount.");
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
