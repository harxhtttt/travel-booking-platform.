package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.*;
import com.travel.service.AdminService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Central controller for the Admin Dashboard (analytics, user governance, listings, packages, bookings). */
@WebServlet("/admin/dashboard")
public class AdminDashboardServlet extends HttpServlet {
    private final AdminService adminService = new AdminService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.ADMIN) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String section = resolveSection(req.getParameter("section"));
        req.setAttribute("activeSection", section);

        try {
            AdminStats stats = adminService.computePlatformStats();
            req.setAttribute("adminStats", stats);
            req.setAttribute("totalUsers", stats.getTotalUsers());
            req.setAttribute("totalListings", stats.getTotalListings());
            req.setAttribute("totalPending", stats.getPendingListings());
            req.setAttribute("totalBookings", stats.getTotalBookings());

            if ("overview".equals(section)) {
                List<Listing> pending = adminService.getListings(null, null, ListingStatus.PENDING);
                req.setAttribute("pendingListings", pending);
                req.setAttribute("agentNames", adminService.getUserNamesMap());
                req.setAttribute("recentActivity", adminService.getRecentPlatformActivity());
            } else if ("users".equals(section)) {
                String uq = trimParam(req.getParameter("uq"));
                Role urole = parseEnum(req.getParameter("urole"), Role.class);
                Boolean uactive = parseBool(req.getParameter("uactive"));
                req.setAttribute("usersList", adminService.getUsers(uq, urole, uactive));
                req.setAttribute("filterUq", uq);
                req.setAttribute("filterUrole", urole != null ? urole.name() : "");
                req.setAttribute("filterUactive", trimParam(req.getParameter("uactive")));

                String editUserRaw = req.getParameter("editUserId");
                if (editUserRaw != null && editUserRaw.trim().matches("\\d+")) {
                    try {
                        req.setAttribute("editingUser", adminService.getUserById(Integer.parseInt(editUserRaw.trim())));
                    } catch (TravelException e) {
                        req.getSession().setAttribute("error", e.getMessage());
                    }
                }
            } else if ("settings".equals(section)) {
                req.setAttribute("settingsList", adminService.getAllSettings());
            } else if ("listings".equals(section)) {
                String lq = trimParam(req.getParameter("lq"));
                ListingType ltype = parseEnum(req.getParameter("ltype"), ListingType.class);
                ListingStatus lstatus = parseEnum(req.getParameter("lstatus"), ListingStatus.class);
                req.setAttribute("listingsList", adminService.getListings(lq, ltype, lstatus));
                req.setAttribute("agentNames", adminService.getUserNamesMap());
                req.setAttribute("filterLq", lq);
                req.setAttribute("filterLtype", ltype != null ? ltype.name() : "");
                req.setAttribute("filterLstatus", lstatus != null ? lstatus.name() : "");
            } else if ("packages".equals(section)) {
                String pq = trimParam(req.getParameter("pq"));
                Boolean pactive = parseBool(req.getParameter("pactive"));
                req.setAttribute("packagesList", adminService.getPackages(pq, pactive));
                req.setAttribute("agentNames", adminService.getUserNamesMap());
                req.setAttribute("filterPq", pq);
                req.setAttribute("filterPactive", trimParam(req.getParameter("pactive")));
            } else if ("bookings".equals(section)) {
                String bq = trimParam(req.getParameter("bq"));
                BookingStatus bstatus = parseEnum(req.getParameter("bstatus"), BookingStatus.class);
                ListingType btype = parseEnum(req.getParameter("btype"), ListingType.class);
                req.setAttribute("bookingsList", adminService.getBookings(bq, bstatus, btype));
                req.setAttribute("filterBq", bq);
                req.setAttribute("filterBstatus", bstatus != null ? bstatus.name() : "");
                req.setAttribute("filterBtype", btype != null ? btype.name() : "");
            }
        } catch (DataAccessException e) {
            getServletContext().log("Database error loading admin dashboard", e);
            req.getSession().setAttribute("error", "Unable to load platform administration data right now.");
        }

        req.getRequestDispatcher("/admin/dashboard.jsp").forward(req, resp);
    }

    private String resolveSection(String raw) {
        if ("users".equalsIgnoreCase(raw)) return "users";
        if ("listings".equalsIgnoreCase(raw)) return "listings";
        if ("packages".equalsIgnoreCase(raw)) return "packages";
        if ("bookings".equalsIgnoreCase(raw)) return "bookings";
        if ("settings".equalsIgnoreCase(raw)) return "settings";
        return "overview";
    }

    private String trimParam(String val) {
        return val == null ? "" : val.trim();
    }

    private Boolean parseBool(String raw) {
        if ("true".equalsIgnoreCase(raw)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(raw)) return Boolean.FALSE;
        return null;
    }

    private <E extends Enum<E>> E parseEnum(String raw, Class<E> enumType) {
        if (raw == null || raw.trim().isEmpty()) return null;
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
