package com.travel.servlet;

import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.model.CarListing;
import com.travel.model.ListingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Servlet for Travel Agents to submit new rental car listings for admin approval. */
@WebServlet("/agent/add-car")
public class AgentCarListingServlet extends HttpServlet {
    private static final int MAX_TITLE_LENGTH = 150;
    private static final int MAX_FIELD_LENGTH = 100;
    private static final int MAX_CARS = 1000;

    private final ListingDao listingDao = new ListingDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            String title = trimParam(req.getParameter("title"));
            String pickupCity = trimParam(req.getParameter("pickupCity"));
            String carType = trimParam(req.getParameter("carType"));
            String rawPrice = trimParam(req.getParameter("price"));
            String rawCars = trimParam(req.getParameter("cars"));

            validateLength(title, "Car model / title", 2, MAX_TITLE_LENGTH);
            validateLength(pickupCity, "Pickup location", 2, MAX_FIELD_LENGTH);
            validateLength(carType, "Car type", 2, MAX_FIELD_LENGTH);

            if (rawPrice.isEmpty() || rawCars.isEmpty()) {
                throw new IllegalArgumentException("Price per day and available cars are required.");
            }

            double price = Double.parseDouble(rawPrice);
            int availableCars = Integer.parseInt(rawCars);
            if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 10_000_000) {
                throw new IllegalArgumentException("Price per day must be a valid positive amount.");
            }
            if (availableCars <= 0 || availableCars > MAX_CARS) {
                throw new IllegalArgumentException("Available cars must be between 1 and " + MAX_CARS + ".");
            }

            CarListing car = new CarListing(0, user.getId(), title, price, availableCars, ListingStatus.PENDING, pickupCity, carType);
            listingDao.save(car);
            req.getSession().setAttribute("success", "Rental car listing submitted for admin approval.");
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("error", "Price per day and available cars must be valid numbers.");
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error while adding rental car listing", e);
            req.getSession().setAttribute("error", "Unable to save rental car listing right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=listings");
    }

    private String trimParam(String val) {
        return val == null ? "" : val.trim();
    }

    private void validateLength(String value, String label, int min, int max) {
        if (value.length() < min || value.length() > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + " characters.");
        }
    }
}
