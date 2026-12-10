package com.travel.servlet;

import com.travel.exception.TravelException;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.BookingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Servlet for cancelling a traveler's booking. */
@WebServlet("/traveler/cancel")
public class CancelBookingServlet extends HttpServlet {
    private final BookingService bookingService = new BookingService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.TRAVELER) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            String rawBookingId = req.getParameter("bookingId");
            if (rawBookingId == null || rawBookingId.trim().isEmpty()) {
                throw new IllegalArgumentException("Booking ID is required.");
            }
            int bookingId = Integer.parseInt(rawBookingId.trim());
            bookingService.cancel(bookingId, user.getId());
            req.getSession().setAttribute("success", "Booking #" + bookingId + " cancelled successfully.");
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("error", "Invalid booking identifier provided.");
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (Exception e) {
            getServletContext().log("Unexpected error during booking cancellation", e);
            req.getSession().setAttribute("error", "Unable to cancel booking right now. Please try again.");
        }

        String rawTab = req.getParameter("tab");
        String redirectTab;
        if ("flights".equalsIgnoreCase(rawTab)) {
            redirectTab = "flights";
        } else if ("cars".equalsIgnoreCase(rawTab)) {
            redirectTab = "cars";
        } else if ("itineraries".equalsIgnoreCase(rawTab)) {
            redirectTab = "itineraries";
        } else {
            redirectTab = "hotels";
        }
        resp.sendRedirect(req.getContextPath() + "/traveler/dashboard?tab=" + redirectTab);
    }
}
