package com.travel.servlet;

import com.travel.exception.DataAccessException;
import com.travel.exception.TravelException;
import com.travel.service.AuthService;
import com.travel.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/register")
public class RegisterServlet extends HttpServlet {
    private final AuthService authService = new AuthService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        CsrfUtil.getOrCreateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            authService.register(req.getParameter("name"), req.getParameter("email"), req.getParameter("password"));
            resp.sendRedirect(req.getContextPath() + "/login?msg=Registration+successful");
        } catch (TravelException e) {
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", e.getMessage());
            req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
        } catch (DataAccessException e) {
            getServletContext().log("Database error during registration", e);
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", "Unable to complete registration right now. Please try again later.");
            req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
        } catch (Exception e) {
            getServletContext().log("Unexpected error during registration", e);
            CsrfUtil.getOrCreateToken(req.getSession(true));
            req.setAttribute("error", "An unexpected error occurred during registration.");
            req.getRequestDispatcher("/WEB-INF/jsp/register.jsp").forward(req, resp);
        }
    }
}
