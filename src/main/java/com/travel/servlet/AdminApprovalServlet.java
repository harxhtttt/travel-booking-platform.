package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.ListingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.AdminService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Servlet for Admin approving or rejecting agent listings. */
@WebServlet("/admin/approve")
public class AdminApprovalServlet extends HttpServlet {
    private final AdminService adminService = new AdminService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.ADMIN) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String returnSection = "listings".equalsIgnoreCase(req.getParameter("returnSection")) ? "listings" : "overview";
        try {
            int listingId = Integer.parseInt(req.getParameter("listingId").trim());
            String action = req.getParameter("action");

            // Approve or reject the selected agent listing
            if ("APPROVE".equals(action)) {
                adminService.updateListingApproval(listingId, ListingStatus.APPROVED);
                req.getSession().setAttribute("success", "Listing #" + listingId + " approved successfully.");
            } else if ("REJECT".equals(action)) {
                adminService.updateListingApproval(listingId, ListingStatus.REJECTED);
                req.getSession().setAttribute("success", "Listing #" + listingId + " rejected.");
            } else {
                throw new IllegalArgumentException("Invalid approval action.");
            }
        } catch (NumberFormatException | NullPointerException e) {
            req.getSession().setAttribute("error", "Invalid listing identifier.");
        } catch (IllegalArgumentException | TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error during listing approval", e);
            req.getSession().setAttribute("error", "Unable to update listing status right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/admin/dashboard?section=" + returnSection);
    }
}
