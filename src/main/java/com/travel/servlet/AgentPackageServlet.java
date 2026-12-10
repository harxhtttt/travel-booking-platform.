package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.Role;
import com.travel.model.TravelPackage;
import com.travel.model.User;
import com.travel.service.TravelPackageService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Handles Travel Agent CRUD operations for curated travel packages. */
@WebServlet("/agent/packages")
public class AgentPackageServlet extends HttpServlet {
    private final TravelPackageService packageService = new TravelPackageService();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String action = req.getParameter("action");
        try {
            if ("create".equals(action)) {
                TravelPackage created = packageService.createPackage(
                    user.getId(),
                    req.getParameter("name"),
                    req.getParameter("destination"),
                    req.getParameter("description"),
                    parseInt(req.getParameter("durationDays"), "duration days"),
                    parseDouble(req.getParameter("price"), "package price"),
                    "true".equalsIgnoreCase(req.getParameter("active")) || "on".equalsIgnoreCase(req.getParameter("active")),
                    parseListingIds(req.getParameterValues("listingIds"))
                );
                req.getSession().setAttribute("success", "Travel package \"" + created.getName() + "\" created.");
            } else if ("update".equals(action)) {
                int packageId = parseInt(req.getParameter("packageId"), "package ID");
                TravelPackage updated = packageService.updatePackage(
                    packageId,
                    user.getId(),
                    req.getParameter("name"),
                    req.getParameter("destination"),
                    req.getParameter("description"),
                    parseInt(req.getParameter("durationDays"), "duration days"),
                    parseDouble(req.getParameter("price"), "package price"),
                    "true".equalsIgnoreCase(req.getParameter("active")) || "on".equalsIgnoreCase(req.getParameter("active")),
                    parseListingIds(req.getParameterValues("listingIds"))
                );
                req.getSession().setAttribute("success", "Travel package \"" + updated.getName() + "\" updated.");
            } else if ("delete".equals(action)) {
                int packageId = parseInt(req.getParameter("packageId"), "package ID");
                packageService.deletePackage(packageId, user.getId());
                req.getSession().setAttribute("success", "Travel package #" + packageId + " deleted.");
            } else {
                throw new IllegalArgumentException("Unsupported package action.");
            }
        } catch (IllegalArgumentException | TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error managing travel package", e);
            req.getSession().setAttribute("error", "Unable to save travel package right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=packages");
    }

    private List<Integer> parseListingIds(String[] rawIds) {
        List<Integer> ids = new ArrayList<>();
        if (rawIds == null) return ids;
        for (String raw : rawIds) {
            if (raw != null && raw.trim().matches("\\d+")) {
                ids.add(Integer.parseInt(raw.trim()));
            }
        }
        return ids;
    }

    private int parseInt(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) throw new IllegalArgumentException("Valid " + field + " is required.");
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + ".");
        }
    }

    private double parseDouble(String raw, String field) {
        if (raw == null || raw.trim().isEmpty()) throw new IllegalArgumentException("Valid " + field + " is required.");
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid " + field + ".");
        }
    }
}
