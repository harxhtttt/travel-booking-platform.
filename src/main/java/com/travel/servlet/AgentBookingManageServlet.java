package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.BookingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.BookingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Allows Travel Agents to confirm or cancel bookings associated with their own listings. */
@WebServlet("/agent/bookings/manage")
public class AgentBookingManageServlet extends HttpServlet {
    private final BookingService bookingService = new BookingService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String section = "overview".equalsIgnoreCase(req.getParameter("returnSection")) ? "overview" : "bookings";
        try {
            int bookingId = Integer.parseInt(req.getParameter("bookingId").trim());
            String action = req.getParameter("action");
            BookingStatus targetStatus;
            if ("CONFIRM".equalsIgnoreCase(action)) {
                targetStatus = BookingStatus.CONFIRMED;
            } else if ("CANCEL".equalsIgnoreCase(action)) {
                targetStatus = BookingStatus.CANCELLED;
            } else {
                throw new IllegalArgumentException("Unsupported booking action.");
            }

            bookingService.agentUpdateBookingStatus(bookingId, user.getId(), targetStatus);
            req.getSession().setAttribute("success", "Booking #" + bookingId + " marked as " + targetStatus.name() + ".");
        } catch (NumberFormatException | NullPointerException e) {
            req.getSession().setAttribute("error", "Invalid booking identifier.");
        } catch (IllegalArgumentException | TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error updating agent booking", e);
            req.getSession().setAttribute("error", "Unable to update booking status right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=" + section);
    }
}
