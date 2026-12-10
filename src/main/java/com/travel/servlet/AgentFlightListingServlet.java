package com.travel.servlet;

import com.travel.dao.ListingDao;
import com.travel.exception.DataAccessException;
import com.travel.model.FlightListing;
import com.travel.model.ListingStatus;
import com.travel.model.Role;
import com.travel.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/** Servlet for Travel Agents to submit new flight listings for admin approval. */
@WebServlet("/agent/add-flight")
public class AgentFlightListingServlet extends HttpServlet {
    private static final int MAX_AIRLINE_LENGTH = 100;
    private static final int MAX_FLIGHT_NUMBER_LENGTH = 30;
    private static final int MAX_CITY_LENGTH = 100;
    private static final int MAX_SEATS = 1000;

    private final ListingDao listingDao = new ListingDao();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        if (user == null || user.getRole() != Role.AGENT) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        try {
            String airlineName = trimParam(req.getParameter("airlineName"));
            String flightNumber = trimParam(req.getParameter("flightNumber")).toUpperCase();
            String origin = trimParam(req.getParameter("origin"));
            String destination = trimParam(req.getParameter("destination"));
            String rawDeparture = trimParam(req.getParameter("departureTime"));
            String rawArrival = trimParam(req.getParameter("arrivalTime"));
            String rawPrice = trimParam(req.getParameter("price"));
            String rawSeats = trimParam(req.getParameter("seats"));

            validateText(airlineName, "Airline name", 2, MAX_AIRLINE_LENGTH);
            validateText(flightNumber, "Flight number", 2, MAX_FLIGHT_NUMBER_LENGTH);
            validateText(origin, "Origin", 2, MAX_CITY_LENGTH);
            validateText(destination, "Destination", 2, MAX_CITY_LENGTH);

            if (origin.equalsIgnoreCase(destination)) {
                throw new IllegalArgumentException("Origin and destination cannot be the same.");
            }
            if (rawDeparture.isEmpty() || rawArrival.isEmpty() || rawPrice.isEmpty() || rawSeats.isEmpty()) {
                throw new IllegalArgumentException("Departure time, arrival time, price, and seats are required.");
            }

            LocalDateTime departureTime = LocalDateTime.parse(rawDeparture);
            LocalDateTime arrivalTime = LocalDateTime.parse(rawArrival);
            if (!departureTime.isAfter(LocalDateTime.now())) {
                throw new IllegalArgumentException("Departure date and time must be in the future.");
            }
            if (!arrivalTime.isAfter(departureTime)) {
                throw new IllegalArgumentException("Arrival date and time must be after departure.");
            }

            double price = Double.parseDouble(rawPrice);
            int seats = Integer.parseInt(rawSeats);
            if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 10_000_000) {
                throw new IllegalArgumentException("Ticket price must be a valid positive INR amount.");
            }
            if (seats <= 0 || seats > MAX_SEATS) {
                throw new IllegalArgumentException("Available seats must be between 1 and " + MAX_SEATS + ".");
            }

            String title = buildTitle(airlineName, flightNumber, origin, destination);
            FlightListing flight = new FlightListing(
                0, user.getId(), title, price, seats, ListingStatus.PENDING,
                airlineName, flightNumber, origin, destination, departureTime, arrivalTime
            );
            listingDao.save(flight);
            req.getSession().setAttribute("success", "Flight listing " + flightNumber + " submitted for admin approval.");
        } catch (DateTimeParseException e) {
            req.getSession().setAttribute("error", "Invalid departure or arrival date/time format.");
        } catch (NumberFormatException e) {
            req.getSession().setAttribute("error", "Ticket price and available seats must be valid numbers.");
        } catch (IllegalArgumentException e) {
            req.getSession().setAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            getServletContext().log("Database error while adding flight listing", e);
            req.getSession().setAttribute("error", "Unable to save flight listing right now.");
        }

        resp.sendRedirect(req.getContextPath() + "/agent/dashboard?section=listings");
    }

    private String trimParam(String val) {
        return val == null ? "" : val.trim();
    }

    private void validateText(String value, String label, int min, int max) {
        if (value.length() < min || value.length() > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max + " characters.");
        }
    }

    private String buildTitle(String airlineName, String flightNumber, String origin, String destination) {
        String full = airlineName + " " + flightNumber + " (" + origin + " -> " + destination + ")";
        return full.length() <= 150 ? full : full.substring(0, 150);
    }
}
