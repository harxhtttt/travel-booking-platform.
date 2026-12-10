package com.travel.servlet;

import com.travel.dao.ListingDao;
import com.travel.exception.TravelException;
import com.travel.model.CarListing;
import com.travel.model.FlightListing;
import com.travel.model.Listing;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.BookingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** Servlet for booking hotel, flight, or rental car listings. */
@WebServlet("/traveler/book")
public class BookingServlet extends HttpServlet {
    private final BookingService bookingService = new BookingService();
    private final ListingDao listingDao = new ListingDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String redirectTab = "hotels";
        try {
            String rawListingId = req.getParameter("listingId");
            if (rawListingId == null || rawListingId.trim().isEmpty()) {
                throw new IllegalArgumentException("Listing identifier is required.");
            }
            int listingId = Integer.parseInt(rawListingId.trim());
            Listing listing = listingDao.findById(listingId);

            // Handle booking dates and price feedback per listing type (Flight, Car, or Hotel)
            LocalDate startDate;
            LocalDate endDate;
            if (listing instanceof FlightListing flight) {
                redirectTab = "flights";
                if (flight.getDepartureTime() == null) {
                    throw new IllegalArgumentException("Flight departure schedule is missing.");
                }
                startDate = flight.getDepartureTime().toLocalDate();
                endDate = flight.getArrivalTime() != null ? flight.getArrivalTime().toLocalDate() : startDate;
                bookingService.book(user.getId(), listingId, startDate, endDate);
                req.getSession().setAttribute("success", "Flight ticket (" + flight.getFlightNumber() + ") booked successfully!");
            } else if (listing instanceof CarListing car) {
                redirectTab = "cars";
                String rawPickup = firstNonBlank(req.getParameter("pickupDate"), req.getParameter("checkIn"));
                String rawReturn = firstNonBlank(req.getParameter("returnDate"), req.getParameter("checkOut"));
                if (rawPickup == null || rawReturn == null) {
                    throw new IllegalArgumentException("Pickup and return dates are required.");
                }
                startDate = LocalDate.parse(rawPickup.trim());
                endDate = LocalDate.parse(rawReturn.trim());
                bookingService.book(user.getId(), listingId, startDate, endDate);
                double total = bookingService.calculateTotalPrice(car, startDate, endDate);
                req.getSession().setAttribute("success",
                    String.format("Rental car (%s) booked successfully! Total rental price: ₹%.2f", car.getTitle(), total));
            } else {
                String rawCheckIn = req.getParameter("checkIn");
                String rawCheckOut = req.getParameter("checkOut");
                if (rawCheckIn == null || rawCheckOut == null) {
                    throw new IllegalArgumentException("Check-in and check-out dates are required.");
                }
                startDate = LocalDate.parse(rawCheckIn.trim());
                endDate = LocalDate.parse(rawCheckOut.trim());
                bookingService.book(user.getId(), listingId, startDate, endDate);
                req.getSession().setAttribute("success", "Hotel booking confirmed successfully!");
            }
        } catch (DateTimeParseException | IllegalArgumentException e) {
            req.getSession().setAttribute("error", "Invalid dates or listing provided.");
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (Exception e) {
            getServletContext().log("Unexpected error during booking", e);
            req.getSession().setAttribute("error", "Unable to process booking right now. Please try again.");
        }

        resp.sendRedirect(req.getContextPath() + "/traveler/dashboard?tab=" + redirectTab);
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.trim().isEmpty()) return primary;
        if (fallback != null && !fallback.trim().isEmpty()) return fallback;
        return null;
    }
}
