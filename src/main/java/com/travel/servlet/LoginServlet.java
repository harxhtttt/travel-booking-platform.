package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.User;
import com.travel.service.AuthService;
import com.travel.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CsrfUtil.getOrCreateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            User user = authService.login(req.getParameter("email"), req.getParameter("password"));

            // Regenerate session ID on login to prevent session fixation
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("user", user);
            session.setAttribute(CsrfUtil.CSRF_TOKEN_ATTR, CsrfUtil.generateToken());

            switch (user.getRole()) {
                case ADMIN: resp.sendRedirect(req.getContextPath() + "/admin/dashboard"); break;
                case AGENT: resp.sendRedirect(req.getContextPath() + "/agent/dashboard"); break;
                case TRAVELER: resp.sendRedirect(req.getContextPath() + "/traveler/dashboard"); break;
            }
        } catch (UnauthorizedActionException e) {
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            getServletContext().log("Database error during login", e);
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", "Unable to sign in right now. Please try again later.");
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
        } catch (Exception e) {
            getServletContext().log("Unexpected error during login", e);
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", "An unexpected error occurred during login.");
            req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
        }
    }
}
