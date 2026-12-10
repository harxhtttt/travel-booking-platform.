package com.travel.servlet;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.Booking;
import com.travel.model.BookingStatus;
import com.travel.model.Itinerary;
import com.travel.model.Listing;
import com.travel.model.ListingStatus;
import com.travel.model.ListingType;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.ItineraryService;
import com.travel.service.MessageService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Servlet for Traveler Dashboard. Shows hotel/flight/car/itinerary tabs and traveler bookings. */
@WebServlet("/traveler/dashboard")
public class TravelerDashboardServlet extends HttpServlet {
    private final BookingDao bookingDao = new BookingDao();
    private final ListingDao listingDao = new ListingDao();
    private final ItineraryService itineraryService = new ItineraryService();
    private final MessageService messageService = new MessageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String tabParam = req.getParameter("tab");
        String activeTab;
        if ("flights".equalsIgnoreCase(tabParam)) {
            activeTab = "flights";
        } else if ("cars".equalsIgnoreCase(tabParam)) {
            activeTab = "cars";
        } else if ("itineraries".equalsIgnoreCase(tabParam)) {
            activeTab = "itineraries";
        } else if ("messages".equalsIgnoreCase(tabParam)) {
            activeTab = "messages";
        } else {
            activeTab = "hotels";
        }
        req.setAttribute("activeTab", activeTab);

        // Load approved listings for the selected tab and the traveler's bookings
        try {
            req.setAttribute("unreadMessageCount", messageService.getTotalUnreadCount(user.getId()));
            if ("flights".equals(activeTab)) {
                req.setAttribute("flightResults", listingDao.searchApprovedFlights(null, null, null));
            } else if ("cars".equals(activeTab)) {
                req.setAttribute("carResults", listingDao.searchApprovedCars(null, null));
            } else if ("hotels".equals(activeTab)) {
                req.setAttribute("hotelResults", listingDao.findByTypeAndStatus(ListingType.HOTEL, ListingStatus.APPROVED));
            }
            populateBookings(req, user.getId(), bookingDao, listingDao);
            if ("itineraries".equals(activeTab)) {
                populateItineraries(req, user.getId(), itineraryService);
            } else if ("messages".equals(activeTab)) {
                MessageServlet.populateMessages(req, user, messageService);
            }
        } catch (DataAccessException e) {
            getServletContext().log("Database error loading traveler dashboard", e);
            req.getSession().setAttribute("error", "Unable to load dashboard data right now.");
        }

        req.getRequestDispatcher("/traveler/dashboard.jsp").forward(req, resp);
    }

    static void populateBookings(HttpServletRequest req, int travelerId, BookingDao bookingDao, ListingDao listingDao) {
        List<Booking> myBookings = bookingDao.findByTraveler(travelerId);
        req.setAttribute("myBookings", myBookings);

        Map<Integer, String> listingTitles = new HashMap<>();
        Map<Integer, Listing> listingMap = new HashMap<>();
        List<Booking> activeBookings = new ArrayList<>();
        for (Booking b : myBookings) {
            if (b.getStatus() != BookingStatus.CANCELLED) {
                activeBookings.add(b);
            }
            // Look up each booked listing title and model once per booking
            if (!listingMap.containsKey(b.getListingId())) {
                Listing l = listingDao.findById(b.getListingId());
                if (l != null) {
                    listingTitles.put(b.getListingId(), l.getTitle());
                    listingMap.put(b.getListingId(), l);
                }
            }
        }
        req.setAttribute("listingTitles", listingTitles);
        req.setAttribute("listingMap", listingMap);
        req.setAttribute("activeBookings", activeBookings);
    }

    static void populateItineraries(HttpServletRequest req, int travelerId, ItineraryService itineraryService) {
        List<Itinerary> itineraries = itineraryService.getTravelerItineraries(travelerId);
        req.setAttribute("itineraries", itineraries);

        Itinerary selected = resolveRequestedItinerary(req, req.getParameter("itineraryId"), itineraries, itineraryService, travelerId);
        if (selected == null) {
            selected = resolveRequestedItinerary(req, req.getParameter("id"), itineraries, itineraryService, travelerId);
        }
        if (selected == null && !itineraries.isEmpty()) {
            selected = itineraries.get(0);
        }
        req.setAttribute("selectedItinerary", selected);

        Itinerary editing = resolveRequestedItinerary(req, req.getParameter("editId"), itineraries, itineraryService, travelerId);
        req.setAttribute("editingItinerary", editing);
    }

    private static Itinerary resolveRequestedItinerary(HttpServletRequest req, String rawId, List<Itinerary> itineraries,
                                                       ItineraryService itineraryService, int travelerId) {
        if (rawId == null || rawId.trim().isEmpty()) return null;
        try {
            int requestedId = Integer.parseInt(rawId.trim());
            for (Itinerary it : itineraries) {
                if (it.getId() == requestedId) {
                    return it;
                }
            }
            // Verify via service to produce accurate authorization/not-found feedback
            return itineraryService.getItinerary(requestedId, travelerId);
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("error", "Invalid itinerary identifier.");
            return null;
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
            return null;
        }
    }
}
