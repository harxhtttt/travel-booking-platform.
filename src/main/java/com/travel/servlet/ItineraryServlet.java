package com.travel.servlet;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.Itinerary;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.ItineraryService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

/** Servlet handling custom itinerary CRUD, day-wise activities, and booking associations. */
@WebServlet("/traveler/itineraries")
public class ItineraryServlet extends HttpServlet {
    private final ItineraryService itineraryService = new ItineraryService();
    private final BookingDao bookingDao = new BookingDao();
    private final ListingDao listingDao = new ListingDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        req.setAttribute("activeTab", "itineraries");
        try {
            TravelerDashboardServlet.populateBookings(req, user.getId(), bookingDao, listingDao);
            TravelerDashboardServlet.populateItineraries(req, user.getId(), itineraryService);
        } catch (DataAccessException e) {
            getServletContext().log("Database error loading itineraries", e);
            req.getSession().setAttribute("error", "Unable to load itineraries right now.");
        }

        req.getRequestDispatcher("/traveler/dashboard.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String action = req.getParameter("action");
        String redirectItineraryId = req.getParameter("itineraryId");

        try {
            if ("create".equals(action)) {
                Itinerary created = handleCreate(req, user.getId());
                redirectItineraryId = String.valueOf(created.getId());
                req.getSession().setAttribute("success", "Itinerary \"" + created.getName() + "\" created!");
            } else if ("update".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                Itinerary updated = handleUpdate(req, id, user.getId());
                redirectItineraryId = String.valueOf(updated.getId());
                req.getSession().setAttribute("success", "Itinerary \"" + updated.getName() + "\" updated!");
            } else if ("delete".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                itineraryService.deleteItinerary(id, user.getId());
                redirectItineraryId = null;
                req.getSession().setAttribute("success", "Itinerary deleted successfully.");
            } else if ("addActivity".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                handleAddActivity(req, id, user.getId());
                redirectItineraryId = String.valueOf(id);
                req.getSession().setAttribute("success", "Activity added to itinerary timeline.");
            } else if ("deleteActivity".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                int activityId = parseInt(req.getParameter("activityId"), "activity");
                itineraryService.deleteActivity(id, activityId, user.getId());
                redirectItineraryId = String.valueOf(id);
                req.getSession().setAttribute("success", "Activity removed from timeline.");
            } else if ("linkBooking".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                int bookingId = parseInt(req.getParameter("bookingId"), "booking");
                itineraryService.linkBooking(id, bookingId, user.getId());
                redirectItineraryId = String.valueOf(id);
                req.getSession().setAttribute("success", "Booking #" + bookingId + " linked to itinerary.");
            } else if ("unlinkBooking".equals(action)) {
                int id = parseInt(req.getParameter("itineraryId"), "itinerary");
                int bookingId = parseInt(req.getParameter("bookingId"), "booking");
                itineraryService.unlinkBooking(id, bookingId, user.getId());
                redirectItineraryId = String.valueOf(id);
                req.getSession().setAttribute("success", "Booking #" + bookingId + " removed from itinerary.");
            } else {
                throw new IllegalArgumentException("Unsupported itinerary action.");
            }
        } catch (DateTimeParseException | IllegalArgumentException e) {
            req.getSession().setAttribute("error", e.getMessage() != null ? e.getMessage() : "Invalid input provided.");
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (Exception e) {
            getServletContext().log("Unexpected error handling itinerary action: " + action, e);
            req.getSession().setAttribute("error", "Unable to process itinerary request right now.");
        }

        StringBuilder target = new StringBuilder(req.getContextPath()).append("/traveler/dashboard?tab=itineraries");
        if (redirectItineraryId != null && redirectItineraryId.matches("\\d+")) {
            target.append("&itineraryId=").append(redirectItineraryId);
        }
        resp.sendRedirect(target.toString());
    }

    private Itinerary handleCreate(HttpServletRequest req, int travelerId) throws TravelException {
        String name = req.getParameter("name");
        String destination = req.getParameter("destination");
        LocalDate startDate = parseDate(req.getParameter("startDate"), "start date");
        LocalDate endDate = parseDate(req.getParameter("endDate"), "end date");
        double budget = parseDouble(req.getParameter("estimatedBudget"), "estimated budget");
        return itineraryService.createItinerary(travelerId, name, destination, startDate, endDate, budget);
    }

    private Itinerary handleUpdate(HttpServletRequest req, int id, int travelerId) throws TravelException {
        String name = req.getParameter("name");
        String destination = req.getParameter("destination");
        LocalDate startDate = parseDate(req.getParameter("startDate"), "start date");
        LocalDate endDate = parseDate(req.getParameter("endDate"), "end date");
        double budget = parseDouble(req.getParameter("estimatedBudget"), "estimated budget");
        return itineraryService.updateItinerary(id, travelerId, name, destination, startDate, endDate, budget);
    }

    private void handleAddActivity(HttpServletRequest req, int itineraryId, int travelerId) throws TravelException {
        int dayNumber = parseInt(req.getParameter("dayNumber"), "day number");
        String rawTime = req.getParameter("activityTime");
        LocalTime time = (rawTime == null || rawTime.trim().isEmpty()) ? null : LocalTime.parse(rawTime.trim());
        String location = req.getParameter("location");
        String description = req.getParameter("description");
        String rawExpense = req.getParameter("estimatedExpense");
        double expense = (rawExpense == null || rawExpense.trim().isEmpty()) ? 0.0 : parseDouble(rawExpense, "estimated expense");
        itineraryService.addActivity(itineraryId, travelerId, dayNumber, time, location, description, expense);
    }

    private int parseInt(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Valid " + field + " is required.");
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + " format.");
        }
    }

    private double parseDouble(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Valid " + field + " is required.");
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + " amount.");
        }
    }

    private LocalDate parseDate(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Valid " + field + " is required.");
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid " + field + " format.");
        }
    }
}
