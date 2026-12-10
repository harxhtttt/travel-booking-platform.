package com.travel.servlet;

import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.model.*;
import com.travel.service.BookingService;
import com.travel.service.ListingService;
import com.travel.service.MessageService;
import com.travel.service.TravelPackageService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/** Central controller for the Travel Agent Dashboard (overview analytics, listings, packages, bookings, messaging). */
@WebServlet("/agent/dashboard")
public class AgentDashboardServlet extends HttpServlet {
    private final ListingDao listingDao = new ListingDao();
    private final ListingService listingService = new ListingService();
    private final BookingService bookingService = new BookingService();
    private final TravelPackageService packageService = new TravelPackageService();
    private final MessageService messageService = new MessageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String section = resolveSection(req);
        req.setAttribute("activeSection", section);
        req.setAttribute("activeTab", "messages".equals(section) ? "messages" : "listings");

        try {
            List<Listing> allAgentListings = listingDao.findByAgent(user.getId());
            List<TravelPackage> allAgentPackages = packageService.getAgentPackages(user.getId(), null, null);
            AgentStats stats = bookingService.computeAgentStats(user.getId(), allAgentListings.size(), allAgentPackages.size());
            req.setAttribute("agentStats", stats);
            req.setAttribute("unreadMessageCount", messageService.getTotalUnreadCount(user.getId()));

            if ("overview".equals(section)) {
                List<AgentBookingView> allBookings = bookingService.getAgentBookings(user.getId(), null, null, null);
                req.setAttribute("recentBookings", allBookings.size() > 6 ? allBookings.subList(0, 6) : allBookings);
            } else if ("listings".equals(section)) {
                populateListingsSection(req, user.getId(), allAgentListings);
            } else if ("packages".equals(section)) {
                req.setAttribute("allAgentListings", allAgentListings);
                populatePackagesSection(req, user.getId());
            } else if ("bookings".equals(section)) {
                populateBookingsSection(req, user.getId());
            } else if ("messages".equals(section)) {
                MessageServlet.populateMessages(req, user, messageService);
            }
        } catch (DataAccessException e) {
            getServletContext().log("Database error loading agent dashboard", e);
            req.getSession().setAttribute("error", "Unable to load agent dashboard data right now.");
        }

        req.getRequestDispatcher("/agent/dashboard.jsp").forward(req, resp);
    }

    private String resolveSection(HttpServletRequest req) {
        String raw = req.getParameter("section");
        if (raw == null || raw.trim().isEmpty()) {
            raw = req.getParameter("tab");
        }
        if ("listings".equalsIgnoreCase(raw)) return "listings";
        if ("packages".equalsIgnoreCase(raw)) return "packages";
        if ("bookings".equalsIgnoreCase(raw)) return "bookings";
        if ("messages".equalsIgnoreCase(raw)) return "messages";
        return "overview";
    }

    private void populateListingsSection(HttpServletRequest req, int agentId, List<Listing> allAgentListings) {
        String lq = trimParam(req.getParameter("lq"));
        ListingType ltype = parseEnum(req.getParameter("ltype"), ListingType.class);
        ListingStatus lstatus = parseEnum(req.getParameter("lstatus"), ListingStatus.class);

        List<Listing> filtered = listingService.getAgentListings(agentId, lq, ltype, lstatus);
        req.setAttribute("listings", filtered);
        req.setAttribute("filterLq", lq);
        req.setAttribute("filterLtype", ltype != null ? ltype.name() : "");
        req.setAttribute("filterLstatus", lstatus != null ? lstatus.name() : "");

        String editIdRaw = req.getParameter("editListingId");
        if (editIdRaw != null && editIdRaw.trim().matches("\\d+")) {
            int editId = Integer.parseInt(editIdRaw.trim());
            for (Listing l : allAgentListings) {
                if (l.getId() == editId) {
                    req.setAttribute("editingListing", l);
                    break;
                }
            }
        }
    }

    private void populatePackagesSection(HttpServletRequest req, int agentId) {
        String pq = trimParam(req.getParameter("pq"));
        String pactiveRaw = trimParam(req.getParameter("pactive"));
        Boolean pactive = "true".equalsIgnoreCase(pactiveRaw) ? Boolean.TRUE
                        : ("false".equalsIgnoreCase(pactiveRaw) ? Boolean.FALSE : null);

        req.setAttribute("packages", packageService.getAgentPackages(agentId, pq, pactive));
        req.setAttribute("filterPq", pq);
        req.setAttribute("filterPactive", pactiveRaw);

        String editPkgRaw = req.getParameter("editPackageId");
        if (editPkgRaw != null && editPkgRaw.trim().matches("\\d+")) {
            try {
                int pkgId = Integer.parseInt(editPkgRaw.trim());
                req.setAttribute("editingPackage", packageService.getPackageForAgent(pkgId, agentId));
            } catch (TravelException e) {
                req.getSession().setAttribute("error", e.getMessage());
            }
        }
    }

    private void populateBookingsSection(HttpServletRequest req, int agentId) {
        String bq = trimParam(req.getParameter("bq"));
        BookingStatus bstatus = parseEnum(req.getParameter("bstatus"), BookingStatus.class);
        ListingType btype = parseEnum(req.getParameter("btype"), ListingType.class);

        req.setAttribute("agentBookings", bookingService.getAgentBookings(agentId, bq, bstatus, btype));
        req.setAttribute("filterBq", bq);
        req.setAttribute("filterBstatus", bstatus != null ? bstatus.name() : "");
        req.setAttribute("filterBtype", btype != null ? btype.name() : "");
    }

    private String trimParam(String val) {
        return val == null ? "" : val.trim();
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
