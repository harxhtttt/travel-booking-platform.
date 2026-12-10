package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.BookingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.AdminService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Handles Admin management actions for users, system settings, listings, travel packages, and bookings. */
@WebServlet("/admin/manage")
public class AdminManageServlet extends HttpServlet {
    private final AdminService adminService = new AdminService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = (User) req.getSession().getAttribute("user");
        if (admin == null || admin.getRole() != Role.ADMIN) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String action = req.getParameter("action");
        String section = "overview";

        try {
            if ("createUser".equals(action)) {
                section = "users";
                Role role = parseRole(req.getParameter("role"));
                boolean active = isChecked(req.getParameter("active"));
                User created = adminService.createUser(
                    req.getParameter("name"),
                    req.getParameter("email"),
                    req.getParameter("password"),
                    role,
                    active
                );
                req.getSession().setAttribute("success", "User account \"" + created.getEmail() + "\" (" + created.getRole() + ") created.");
            } else if ("updateUser".equals(action)) {
                section = "users";
                int userId = parseInt(req.getParameter("userId"), "user ID");
                Role role = parseRole(req.getParameter("role"));
                boolean active = isChecked(req.getParameter("active"));
                User updated = adminService.updateUser(
                    userId,
                    admin.getId(),
                    req.getParameter("name"),
                    req.getParameter("email"),
                    role,
                    active,
                    req.getParameter("password")
                );
                req.getSession().setAttribute("success", "User #" + updated.getId() + " (" + updated.getRole() + ") updated.");
            } else if ("deleteUser".equals(action)) {
                section = "users";
                int userId = parseInt(req.getParameter("userId"), "user ID");
                adminService.deleteUser(userId, admin.getId());
                req.getSession().setAttribute("success", "User #" + userId + " deleted.");
            } else if ("toggleUser".equals(action)) {
                section = "users";
                int userId = parseInt(req.getParameter("userId"), "user ID");
                boolean active = Boolean.parseBoolean(req.getParameter("active"));
                adminService.setUserActiveStatus(userId, admin.getId(), active);
                req.getSession().setAttribute("success", "User #" + userId + " " + (active ? "activated" : "deactivated") + ".");
            } else if ("saveSetting".equals(action)) {
                section = "settings";
                String key = req.getParameter("settingKey");
                String value = req.getParameter("settingValue");
                adminService.saveSetting(key, value);
                req.getSession().setAttribute("success", "Setting '" + key.trim().toLowerCase() + "' saved.");
            } else if ("deleteSetting".equals(action)) {
                section = "settings";
                String key = req.getParameter("settingKey");
                adminService.deleteSetting(key);
                req.getSession().setAttribute("success", "Setting '" + key.trim().toLowerCase() + "' deleted.");
            } else if ("deleteListing".equals(action)) {
                section = "listings";
                int listingId = parseInt(req.getParameter("listingId"), "listing ID");
                adminService.deleteListing(listingId);
                req.getSession().setAttribute("success", "Listing #" + listingId + " deleted.");
            } else if ("togglePackage".equals(action)) {
                section = "packages";
                int packageId = parseInt(req.getParameter("packageId"), "package ID");
                boolean active = Boolean.parseBoolean(req.getParameter("active"));
                adminService.setPackageActiveStatus(packageId, active);
                req.getSession().setAttribute("success", "Travel package #" + packageId + " " + (active ? "activated" : "deactivated") + ".");
            } else if ("deletePackage".equals(action)) {
                section = "packages";
                int packageId = parseInt(req.getParameter("packageId"), "package ID");
                adminService.deletePackage(packageId);
                req.getSession().setAttribute("success", "Travel package #" + packageId + " deleted.");
            } else if ("updateBooking".equals(action)) {
                section = "bookings";
                int bookingId = parseInt(req.getParameter("bookingId"), "booking ID");
                String rawStatus = req.getParameter("status");
                BookingStatus targetStatus = BookingStatus.valueOf(rawStatus.trim().toUpperCase());
                adminService.updateBookingStatus(bookingId, targetStatus);
                req.getSession().setAttribute("success", "Booking #" + bookingId + " updated to " + targetStatus.name() + ".");
            } else {
                throw new IllegalArgumentException("Unsupported admin management action.");
            }
        } catch (IllegalArgumentException | NullPointerException e) {
            req.getSession().setAttribute("error", e.getMessage() != null ? e.getMessage() : "Invalid request parameters.");
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error during admin management action: " + action, e);
            req.getSession().setAttribute("error", "Unable to complete action right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/admin/dashboard?section=" + section);
    }

    private boolean isChecked(String raw) {
        return "true".equalsIgnoreCase(raw) || "on".equalsIgnoreCase(raw);
    }

    private Role parseRole(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("User role is required.");
        }
        try {
            return Role.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid role selected.");
        }
    }

    private int parseInt(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) throw new IllegalArgumentException("Valid " + field + " is required.");
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + ".");
        }
    }
}
