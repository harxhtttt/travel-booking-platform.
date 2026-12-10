<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.travel.model.User" %>
<%
    User currentUser = (session != null) ? (User) session.getAttribute("user") : null;
    if (currentUser != null && currentUser.isActive()) {
        switch (currentUser.getRole()) {
            case ADMIN:
                response.sendRedirect(request.getContextPath() + "/admin/dashboard");
                return;
            case AGENT:
                response.sendRedirect(request.getContextPath() + "/agent/dashboard");
                return;
            case TRAVELER:
                response.sendRedirect(request.getContextPath() + "/traveler/dashboard");
                return;
        }
    }
    response.sendRedirect(request.getContextPath() + "/login");
%>
