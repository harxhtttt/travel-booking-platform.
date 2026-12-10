package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.ListingService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Handles Travel Agent listing updates (title, price, availability) and deletions with ownership verification. */
@WebServlet("/agent/listings/manage")
public class AgentListingManageServlet extends HttpServlet {
    private final ListingService listingService = new ListingService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String action = req.getParameter("action");
        try {
            int listingId = Integer.parseInt(req.getParameter("listingId").trim());
            if ("update".equals(action)) {
                String title = req.getParameter("title");
                double price = Double.parseDouble(req.getParameter("price").trim());
                int availableCount = Integer.parseInt(req.getParameter("availableCount").trim());
                listingService.updateAgentListing(listingId, user.getId(), title, price, availableCount);
                req.getSession().setAttribute("success", "Listing #" + listingId + " updated successfully.");
            } else if ("delete".equals(action)) {
                listingService.deleteAgentListing(listingId, user.getId());
                req.getSession().setAttribute("success", "Listing #" + listingId + " deleted.");
            } else {
                throw new IllegalArgumentException("Unsupported listing action.");
            }
        } catch (NumberFormatException | NullPointerException e) {
            req.getSession().setAttribute("error", "Please enter valid numbers for listing ID, price, and availability.");
        } catch (IllegalArgumentException | TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error managing agent listing", e);
            req.getSession().setAttribute("error", "Unable to update listing right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=listings");
    }
}
