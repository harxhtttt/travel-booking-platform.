package com.travel.servlet;

import com.travel.dao.BookingDao;
import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.ConversationSummary;
import com.travel.model.Message;
import com.travel.model.Role;
import com.travel.model.User;
import com.travel.service.BookingService;
import com.travel.service.MessageService;
import com.travel.service.TravelPackageService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.Collections;
import java.util.List;

/** Handles HTML and AJAX JSON endpoints for traveler-agent messaging. */
@WebServlet(urlPatterns = {"/traveler/messages", "/agent/messages"})
public class MessageServlet extends HttpServlet {
    private final MessageService messageService = new MessageService();
    private final ListingDao listingDao = new ListingDao();
    private final BookingDao bookingDao = new BookingDao();
    private final BookingService bookingService = new BookingService();
    private final TravelPackageService packageService = new TravelPackageService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (!isAuthorizedForPath(req, user)) {
            if ("json".equalsIgnoreCase(req.getParameter("format"))) {
                writeJsonError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        if ("json".equalsIgnoreCase(req.getParameter("format"))) {
            handleJsonGet(req, resp, user);
            return;
        }

        req.setAttribute("activeTab", "messages");
        req.setAttribute("activeSection", "messages");
        try {
            if (user.getRole() == Role.TRAVELER) {
                TravelerDashboardServlet.populateBookings(req, user.getId(), bookingDao, listingDao);
                populateMessages(req, user, messageService);
                req.getRequestDispatcher("/traveler/dashboard.jsp").forward(req, resp);
            } else {
                var agentListings = listingDao.findByAgent(user.getId());
                var agentPackages = packageService.getAgentPackages(user.getId(), null, null);
                req.setAttribute("listings", agentListings);
                req.setAttribute("agentStats", bookingService.computeAgentStats(user.getId(), agentListings.size(), agentPackages.size()));
                populateMessages(req, user, messageService);
                req.getRequestDispatcher("/agent/dashboard.jsp").forward(req, resp);
            }
        } catch (DataAccessException e) {
            getServletContext().log("Database error loading messages", e);
            req.getSession().setAttribute("error", "Unable to load messages right now.");
            resp.sendRedirect(req.getContextPath() + dashboardPath(user));
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        boolean isAjax = "1".equals(req.getParameter("ajax"));

        if (!isAuthorizedForPath(req, user)) {
            if (isAjax) {
                writeJsonError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            } else {
                resp.sendRedirect(req.getContextPath() + "/login");
            }
            return;
        }

        String rawPartnerId = req.getParameter("partnerId");
        String content = req.getParameter("content");

        try {
            if (rawPartnerId == null || rawPartnerId.trim().isEmpty()) {
                throw new IllegalArgumentException("Recipient is required.");
            }
            int partnerId = Integer.parseInt(rawPartnerId.trim());
            Message sent = messageService.sendMessage(user, partnerId, content);

            if (isAjax) {
                List<Message> messages = messageService.getConversation(user, partnerId, true);
                List<ConversationSummary> conversations = messageService.getConversations(user);
                int totalUnread = messageService.getTotalUnreadCount(user.getId());
                writeConversationJson(resp, user, partnerId, totalUnread, conversations, messages, sent);
                return;
            }
            req.getSession().setAttribute("success", "Message sent.");
            resp.sendRedirect(req.getContextPath() + dashboardPath(user) + "?tab=messages&partnerId=" + partnerId);
        } catch (UnauthorizedActionException e) {
            if (isAjax) {
                writeJsonError(resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
            } else {
                req.getSession().setAttribute("error", e.getMessage());
                resp.sendRedirect(req.getContextPath() + dashboardPath(user) + "?tab=messages");
            }
        } catch (TravelException | IllegalArgumentException e) {
            if (isAjax) {
                writeJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            } else {
                req.getSession().setAttribute("error", e.getMessage());
                String suffix = (rawPartnerId != null && rawPartnerId.trim().matches("\\d+"))
                    ? "&partnerId=" + rawPartnerId.trim() : "";
                resp.sendRedirect(req.getContextPath() + dashboardPath(user) + "?tab=messages" + suffix);
            }
        } catch (DataAccessException e) {
            getServletContext().log("Database error sending message", e);
            if (isAjax) {
                writeJsonError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to send message right now.");
            } else {
                req.getSession().setAttribute("error", "Unable to send message right now.");
                resp.sendRedirect(req.getContextPath() + dashboardPath(user) + "?tab=messages");
            }
        }
    }

    static void populateMessages(HttpServletRequest req, User currentUser, MessageService messageService) {
        try {
            List<ConversationSummary> conversations = messageService.getConversations(currentUser);
            req.setAttribute("conversations", conversations);
            req.setAttribute("unreadMessageCount", messageService.getTotalUnreadCount(currentUser.getId()));

            int selectedPartnerId = resolveSelectedPartnerId(req, conversations);
            if (selectedPartnerId > 0) {
                User partner = messageService.getAuthorizedPartner(currentUser, selectedPartnerId);
                List<Message> chatMessages = messageService.getConversation(currentUser, selectedPartnerId, true);
                req.setAttribute("selectedPartner", partner);
                req.setAttribute("chatMessages", chatMessages);
                // Refresh unread counts after marking active conversation as read
                req.setAttribute("conversations", messageService.getConversations(currentUser));
                req.setAttribute("unreadMessageCount", messageService.getTotalUnreadCount(currentUser.getId()));
            }
        } catch (TravelException e) {
            req.getSession().setAttribute("error", e.getMessage());
        }
    }

    private void handleJsonGet(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            String rawPartnerId = req.getParameter("partnerId");
            int partnerId = 0;
            List<Message> messages = Collections.emptyList();
            if (rawPartnerId != null && !rawPartnerId.trim().isEmpty()) {
                partnerId = Integer.parseInt(rawPartnerId.trim());
                boolean markRead = !"0".equals(req.getParameter("markRead"));
                messages = messageService.getConversation(user, partnerId, markRead);
            }
            List<ConversationSummary> conversations = messageService.getConversations(user);
            int totalUnread = messageService.getTotalUnreadCount(user.getId());
            writeConversationJson(resp, user, partnerId, totalUnread, conversations, messages, null);
        } catch (UnauthorizedActionException e) {
            writeJsonError(resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
        } catch (TravelException | NumberFormatException e) {
            writeJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error fetching chat JSON", e);
            writeJsonError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to refresh conversation.");
        }
    }

    private static int resolveSelectedPartnerId(HttpServletRequest req, List<ConversationSummary> conversations) {
        String rawPartnerId = req.getParameter("partnerId");
        if (rawPartnerId != null && !rawPartnerId.trim().isEmpty()) {
            try {
                return Integer.parseInt(rawPartnerId.trim());
            } catch (NumberFormatException ignored) {
                req.getSession().setAttribute("error", "Invalid conversation partner.");
                return 0;
            }
        }
        return conversations.isEmpty() ? 0 : conversations.get(0).getPartnerId();
    }

    private boolean isAuthorizedForPath(HttpServletRequest req, User user) {
        if (user == null || !user.isActive()) return false;
        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.startsWith("/traveler")) return user.getRole() == Role.TRAVELER;
        if (path.startsWith("/agent")) return user.getRole() == Role.AGENT;
        return false;
    }

    private String dashboardPath(User user) {
        return user.getRole() == Role.AGENT ? "/agent/dashboard" : "/traveler/dashboard";
    }

    private void writeConversationJson(HttpServletResponse resp, User currentUser, int partnerId, int totalUnread,
                                       List<ConversationSummary> conversations, List<Message> messages,
                                       Message sentMessage) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ok\":true");
        sb.append(",\"currentUserId\":").append(currentUser.getId());
        sb.append(",\"partnerId\":").append(partnerId);
        sb.append(",\"totalUnread\":").append(totalUnread);

        sb.append(",\"conversations\":[");
        for (int i = 0; i < conversations.size(); i++) {
            ConversationSummary c = conversations.get(i);
            if (i > 0) sb.append(',');
            sb.append("{\"partnerId\":").append(c.getPartnerId())
              .append(",\"partnerName\":\"").append(escapeJson(c.getPartnerName())).append('"')
              .append(",\"initials\":\"").append(escapeJson(c.getInitials())).append('"')
              .append(",\"lastMessage\":\"").append(escapeJson(c.getLastMessage())).append('"')
              .append(",\"lastSentAt\":\"").append(escapeJson(c.getFormattedLastSentAt())).append('"')
              .append(",\"unreadCount\":").append(c.getUnreadCount())
              .append('}');
        }
        sb.append(']');

        sb.append(",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append(',');
            appendMessageJson(sb, messages.get(i));
        }
        sb.append(']');

        if (sentMessage != null) {
            sb.append(",\"sentMessage\":");
            appendMessageJson(sb, sentMessage);
        }
        sb.append('}');

        try (PrintWriter out = resp.getWriter()) {
            out.print(sb.toString());
        }
    }

    private void appendMessageJson(StringBuilder sb, Message m) {
        sb.append("{\"id\":").append(m.getId())
          .append(",\"senderId\":").append(m.getSenderId())
          .append(",\"receiverId\":").append(m.getReceiverId())
          .append(",\"senderName\":\"").append(escapeJson(m.getSenderName())).append('"')
          .append(",\"content\":\"").append(escapeJson(m.getContent())).append('"')
          .append(",\"read\":").append(m.isRead())
          .append(",\"sentAt\":\"").append(escapeJson(m.getFormattedSentAt())).append('"')
          .append('}');
    }

    private void writeJsonError(HttpServletResponse resp, int status, String message) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        try (PrintWriter out = resp.getWriter()) {
            out.print("{\"ok\":false,\"error\":\"" + escapeJson(message != null ? message : "Request failed.") + "\"}");
        }
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        StringBuilder out = new StringBuilder(input.length() + 16);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }
}
