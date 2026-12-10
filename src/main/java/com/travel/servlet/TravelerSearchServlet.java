package com.travel.servlet;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.model.CarListing;
import com.travel.model.FlightListing;
import com.travel.model.Listing;
import com.travel.model.ListingType;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.MessageService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Servlet for searching approved hotels, flights, and rental cars. */
@WebServlet("/traveler/search")
public class TravelerSearchServlet extends HttpServlet {
    private static final int MAX_QUERY_LENGTH = 100;

    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final MessageService messageService = new MessageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String searchType = req.getParameter("type");
        String tabParam = req.getParameter("tab");
        String activeTab;
        if ("FLIGHT".equalsIgnoreCase(searchType) || "flights".equalsIgnoreCase(tabParam)) {
            activeTab = "flights";
        } else if ("CAR".equalsIgnoreCase(searchType) || "cars".equalsIgnoreCase(tabParam)) {
            activeTab = "cars";
        } else {
            activeTab = "hotels";
        }
        req.setAttribute("activeTab", activeTab);

        try {
            req.setAttribute("unreadMessageCount", messageService.getTotalUnreadCount(user.getId()));
            if ("flights".equals(activeTab)) {
                handleFlightSearch(req);
            } else if ("cars".equals(activeTab)) {
                handleCarSearch(req);
            } else {
                handleHotelSearch(req);
            }
            TravelerDashboardServlet.populateBookings(req, user.getId(), bookingDao, listingDao);
        } catch (DataAccessException e) {
            getServletContext().log("Database error during search", e);
            req.getSession().setAttribute("error", "Unable to load search results right now.");
        }

        req.getRequestDispatcher("/traveler/dashboard.jsp").forward(req, resp);
    }

    private void handleHotelSearch(HttpServletRequest req) {
        String rawQuery = req.getParameter("q");
        String query = rawQuery == null ? "" : rawQuery.trim();
        if (query.length() > MAX_QUERY_LENGTH) {
            req.getSession().setAttribute("error", "Search query must be " + MAX_QUERY_LENGTH + " characters or fewer.");
            query = query.substring(0, MAX_QUERY_LENGTH);
        }
        if (!query.isEmpty()) {
            List<Listing> searchResults = listingDao.searchApproved(ListingType.HOTEL, query);
            req.setAttribute("searchResults", searchResults);
            req.setAttribute("searchQuery", query);
        }
    }

    private void handleFlightSearch(HttpServletRequest req) {
        String origin = trimAndCap(req.getParameter("origin"));
        String destination = trimAndCap(req.getParameter("destination"));
        String rawDate = req.getParameter("departureDate") == null ? "" : req.getParameter("departureDate").trim();

        LocalDate departureDate = null;
        if (!rawDate.isEmpty()) {
            try {
                departureDate = LocalDate.parse(rawDate);
            } catch (DateTimeParseException e) {
                req.getSession().setAttribute("error", "Invalid departure date format.");
                req.setAttribute("searchOrigin", origin);
                req.setAttribute("searchDestination", destination);
                return;
            }
        }

        List<FlightListing> flightResults = listingDao.searchApprovedFlights(origin, destination, departureDate);
        req.setAttribute("flightResults", flightResults);
        req.setAttribute("searchOrigin", origin);
        req.setAttribute("searchDestination", destination);
        req.setAttribute("searchDepartureDate", rawDate);
        req.setAttribute("flightSearchExecuted", Boolean.TRUE);
    }

    private void handleCarSearch(HttpServletRequest req) {
        String pickupCity = trimAndCap(req.getParameter("pickupCity"));
        String carType = trimAndCap(req.getParameter("carType"));

        List<CarListing> carResults = listingDao.searchApprovedCars(pickupCity, carType);
        req.setAttribute("carResults", carResults);
        req.setAttribute("searchPickupCity", pickupCity);
        req.setAttribute("searchCarType", carType);
        req.setAttribute("carSearchExecuted", Boolean.TRUE);
    }

    private String trimAndCap(String value) {
        if (value == null) return "";
        String trimmed = value.trim();
        return trimmed.length() > MAX_QUERY_LENGTH ? trimmed.substring(0, MAX_QUERY_LENGTH) : trimmed;
    }
}
