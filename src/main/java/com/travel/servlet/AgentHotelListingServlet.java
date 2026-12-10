package com.travel.servlet;

import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.model.HotelListing;
import com.travel.model.ListingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Servlet for adding a hotel listing. */
@WebServlet("/agent/add-hotel")
public class AgentHotelListingServlet extends HttpServlet {
    private static final int MAX_TITLE_LENGTH = 150;
    private static final int MAX_CITY_LENGTH = 100;
    private static final int MAX_ROOMS = 10000;

    private final ListingDao listingDao = new ListingDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            String rawTitle = req.getParameter("title");
            String rawCity = req.getParameter("city");
            String rawPrice = req.getParameter("price");
            String rawRooms = req.getParameter("rooms");

            String title = rawTitle == null ? "" : rawTitle.trim();
            String city = rawCity == null ? "" : rawCity.trim();
            if (title.isEmpty() || title.length() > MAX_TITLE_LENGTH) {
                throw new IllegalArgumentException("Hotel title must be between 1 and " + MAX_TITLE_LENGTH + " characters.");
            }
            if (city.isEmpty() || city.length() > MAX_CITY_LENGTH) {
                throw new IllegalArgumentException("City must be between 1 and " + MAX_CITY_LENGTH + " characters.");
            }
            if (rawPrice == null || rawRooms == null) {
                throw new IllegalArgumentException("Price and rooms are required.");
            }

            double price = Double.parseDouble(rawPrice.trim());
            int rooms = Integer.parseInt(rawRooms.trim());
            if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 10_000_000) {
                throw new IllegalArgumentException("Price must be a valid positive amount.");
            }
            if (rooms <= 0 || rooms > MAX_ROOMS) {
                throw new IllegalArgumentException("Rooms available must be between 1 and " + MAX_ROOMS + ".");
            }

            HotelListing listing = new HotelListing(0, user.getId(), title, price, rooms, ListingStatus.PENDING, city);
            listingDao.save(listing);
            req.getSession().setAttribute("success", "Hotel listing added successfully and is pending approval.");
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("error", "Price and rooms must be valid numbers.");
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error while adding hotel listing", e);
            req.getSession().setAttribute("error", "Unable to save hotel listing right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=listings");
    }
}
