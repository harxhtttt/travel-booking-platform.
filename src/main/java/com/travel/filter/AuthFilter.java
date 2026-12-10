package com.travel.filter;

import com.travel.model.Role;
import com.travel.model.User;
import com.travel.util.CsrfUtil;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/** Enforces role-based authorization, active-account checks, CSRF protection, and security headers. */
@WebFilter("/*")
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getRequestURI().substring(req.getContextPath().length());

        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");

        // Allow static CSS, JavaScript, and images to load without session checks
        if (isStaticResource(path)) {
            chain.doFilter(request, response);
            return;
        }

        // Check if the user is logged in and still active
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("user") : null;

        if (user != null && !user.isActive()) {
            session.invalidate();
            res.sendRedirect(req.getContextPath() + "/login?msg=Account+deactivated");
            return;
        }

        // Apply strict no-cache on auth forms and all authenticated dashboard routes so CSRF tokens are never cached
        if (isProtectedPath(path) || "/login".equals(path) || "/register".equals(path)) {
            applyNoCacheHeaders(res);
        }

        // Prevent unauthorized access to Admin, Agent, and Traveler routes before CSRF validation
        if (path.startsWith("/admin")) {
            if (!hasRole(user, Role.ADMIN)) {
                handleUnauthenticatedAccess(req, res, session);
                return;
            }
            if (path.endsWith(".jsp")) {
                res.sendRedirect(req.getContextPath() + "/admin/dashboard");
                return;
            }
        } else if (path.startsWith("/agent")) {
            if (!hasRole(user, Role.AGENT)) {
                handleUnauthenticatedAccess(req, res, session);
                return;
            }
            if (path.endsWith(".jsp")) {
                res.sendRedirect(req.getContextPath() + "/agent/dashboard");
                return;
            }
        } else if (path.startsWith("/traveler")) {
            if (!hasRole(user, Role.TRAVELER)) {
                handleUnauthenticatedAccess(req, res, session);
                return;
            }
            if (path.endsWith(".jsp")) {
                res.sendRedirect(req.getContextPath() + "/traveler/dashboard");
                return;
            }
        }

        // Validate the CSRF token on every state-changing POST request
        if ("POST".equalsIgnoreCase(req.getMethod())) {
            // Gracefully handle expired sessions on auth & logout submissions without bypassing CSRF
            if (session == null) {
                if ("/logout".equals(path)) {
                    res.sendRedirect(req.getContextPath() + "/login?msg=Logged+out");
                    return;
                }
                if ("/login".equals(path) || "/register".equals(path)) {
                    HttpSession freshSession = req.getSession(true);
                    CsrfUtil.getOrCreateToken(freshSession);
                    String target = "/register".equals(path) ? "/register" : "/login";
                    res.sendRedirect(req.getContextPath() + target + "?msg=Your+session+expired.+Please+try+again.");
                    return;
                }
            }

            String submittedToken = req.getParameter(CsrfUtil.CSRF_PARAM);
            if (submittedToken == null || submittedToken.isEmpty()) {
                submittedToken = req.getHeader("X-CSRF-Token");
            }
            if (!CsrfUtil.isValid(session, submittedToken)) {
                if ("/login".equals(path) || "/register".equals(path)) {
                    // Refresh CSRF token cleanly on stale/back-cached auth form posts without authenticating
                    CsrfUtil.getOrCreateToken(req.getSession(true));
                }
                res.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
                return;
            }
        }

        // Ensure a CSRF token exists in session before rendering GET pages with forms
        if ("GET".equalsIgnoreCase(req.getMethod())) {
            HttpSession activeSession = (session != null) ? session : req.getSession(true);
            CsrfUtil.getOrCreateToken(activeSession);
        }

        chain.doFilter(request, response);
    }

    private void handleUnauthenticatedAccess(HttpServletRequest req, HttpServletResponse res, HttpSession session) throws IOException {
        if ("POST".equalsIgnoreCase(req.getMethod()) && session == null) {
            res.sendRedirect(req.getContextPath() + "/login?msg=Your+session+expired.+Please+sign+in+again.");
            return;
        }
        res.sendRedirect(req.getContextPath() + "/login");
    }

    private boolean isProtectedPath(String path) {
        return path.startsWith("/admin") || path.startsWith("/agent") || path.startsWith("/traveler");
    }

    private boolean hasRole(User user, Role requiredRole) {
        return user != null && user.isActive() && user.getRole() == requiredRole;
    }

    private boolean isStaticResource(String path) {
        return path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/") || "/favicon.ico".equals(path);
    }

    private void applyNoCacheHeaders(HttpServletResponse res) {
        res.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        res.setHeader("Pragma", "no-cache");
        res.setDateHeader("Expires", 0);
    }
}
