package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.*;
import com.travel.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** DAO for Listing entities. Handles polymorphism across Hotel, Flight, and Car details tables. */
public class ListingDao implements Repository<Listing> {

    private static final String BASE_SELECT =
        "SELECT l.*, f.airline_name, f.flight_number, f.origin, f.destination, f.departure_time, f.arrival_time, " +
        "h.city as h_city, c.pickup_city, c.car_type " +
        "FROM listings l " +
        "LEFT JOIN flight_details f ON l.id = f.listing_id " +
        "LEFT JOIN hotel_details h ON l.id = h.listing_id " +
        "LEFT JOIN car_details c ON l.id = c.listing_id ";

    @Override
    public void save(Listing listing) {
        // Insert base listing and type-specific details atomically in one transaction
        String sql = "INSERT INTO listings (agent_id, type, title, price, available_count, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, listing.getAgentId());
                ListingType type = determineType(listing);
                stmt.setString(2, type.name());
                stmt.setString(3, listing.getTitle());
                stmt.setDouble(4, listing.getPrice());
                stmt.setInt(5, listing.getAvailableCount());
                stmt.setString(6, listing.getStatus().name());
                stmt.executeUpdate();

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) listing.setId(rs.getInt(1));
                }

                saveDetails(conn, listing, type);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving listing", e);
        }
    }

    private ListingType determineType(Listing listing) {
        if (listing instanceof FlightListing) return ListingType.FLIGHT;
        if (listing instanceof HotelListing) return ListingType.HOTEL;
        if (listing instanceof CarListing) return ListingType.CAR;
        throw new IllegalArgumentException("Unknown listing type");
    }

    private void saveDetails(Connection conn, Listing listing, ListingType type) throws SQLException {
        if (type == ListingType.FLIGHT) {
            FlightListing fl = (FlightListing) listing;
            String sql = "INSERT INTO flight_details (listing_id, airline_name, flight_number, origin, destination, departure_time, arrival_time) " +
                         "VALUES (?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, fl.getId());
                stmt.setString(2, fl.getAirlineName() != null ? fl.getAirlineName() : "");
                stmt.setString(3, fl.getFlightNumber() != null ? fl.getFlightNumber() : "");
                stmt.setString(4, fl.getOrigin());
                stmt.setString(5, fl.getDestination());
                stmt.setTimestamp(6, Timestamp.valueOf(fl.getDepartureTime()));
                if (fl.getArrivalTime() != null) {
                    stmt.setTimestamp(7, Timestamp.valueOf(fl.getArrivalTime()));
                } else {
                    stmt.setNull(7, Types.TIMESTAMP);
                }
                stmt.executeUpdate();
            }
        } else if (type == ListingType.HOTEL) {
            HotelListing hl = (HotelListing) listing;
            String sql = "INSERT INTO hotel_details (listing_id, city) VALUES (?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, hl.getId());
                stmt.setString(2, hl.getCity());
                stmt.executeUpdate();
            }
        } else if (type == ListingType.CAR) {
            CarListing cl = (CarListing) listing;
            String sql = "INSERT INTO car_details (listing_id, pickup_city, car_type) VALUES (?, ?, ?)";
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setInt(1, cl.getId());
                stmt.setString(2, cl.getPickupCity());
                stmt.setString(3, cl.getCarType());
                stmt.executeUpdate();
            }
        }
    }

    @Override
    public Listing findById(int id) {
        String sql = BASE_SELECT + "WHERE l.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapListing(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding listing by id", e);
        }
        return null;
    }

    @Override
    public List<Listing> findAll() {
        return findListings(BASE_SELECT);
    }

    public List<Listing> findByAgent(int agentId) {
        String sql = BASE_SELECT + "WHERE l.agent_id = ? ORDER BY l.id DESC";
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, agentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding listings by agent", e);
        }
        return listings;
    }

    public List<Listing> findByAgentFiltered(int agentId, String keyword, ListingType typeFilter, ListingStatus statusFilter) {
        return findFiltered(agentId, keyword, typeFilter, statusFilter);
    }

    public List<Listing> findAllFiltered(String keyword, ListingType typeFilter, ListingStatus statusFilter) {
        return findFiltered(null, keyword, typeFilter, statusFilter);
    }

    private List<Listing> findFiltered(Integer agentId, String keyword, ListingType typeFilter, ListingStatus statusFilter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (agentId != null) {
            sql.append("AND l.agent_id = ? ");
            params.add(agentId);
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + DBConnection.escapeLike(keyword.trim()) + "%";
            sql.append("AND (LOWER(l.title) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(h.city) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(f.airline_name) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(f.flight_number) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(f.origin) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(f.destination) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(c.pickup_city) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(c.car_type) LIKE LOWER(?) ESCAPE '\\\\') ");
            for (int i = 0; i < 8; i++) params.add(kw);
        }
        if (typeFilter != null) {
            sql.append("AND l.type = ? ");
            params.add(typeFilter.name());
        }
        if (statusFilter != null) {
            sql.append("AND l.status = ? ");
            params.add(statusFilter.name());
        }
        sql.append("ORDER BY (l.status = 'PENDING') DESC, l.id DESC");

        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Integer val) stmt.setInt(i + 1, val);
                else stmt.setString(i + 1, p.toString());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding filtered listings", e);
        }
        return listings;
    }

    public void updateAgentFields(int listingId, int agentId, String title, double price, int availableCount) {
        String sql = "UPDATE listings SET title = ?, price = ?, available_count = ? WHERE id = ? AND agent_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, title);
            stmt.setDouble(2, price);
            stmt.setInt(3, availableCount);
            stmt.setInt(4, listingId);
            stmt.setInt(5, agentId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating agent listing", e);
        }
    }

    public void deleteByAgent(int listingId, int agentId) {
        String sql = "DELETE FROM listings WHERE id = ? AND agent_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, listingId);
            stmt.setInt(2, agentId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting agent listing", e);
        }
    }

    public List<Listing> findByStatus(ListingStatus status) {
        String sql = BASE_SELECT + "WHERE l.status = ? ORDER BY l.id DESC";
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding listings by status", e);
        }
        return listings;
    }

    public List<Listing> findByTypeAndStatus(ListingType type, ListingStatus status) {
        String sql = BASE_SELECT + "WHERE l.type = ? AND l.status = ?";
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, type.name());
            stmt.setString(2, status.name());
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding listings by type and status", e);
        }
        return listings;
    }

    public List<Listing> searchApproved(ListingType type, String keyword) {
        if (type == null || keyword == null || keyword.trim().isEmpty()) {
            return new ArrayList<>();
        }
        String kw = "%" + DBConnection.escapeLike(keyword.trim()) + "%";
        String sql = BASE_SELECT +
                     "WHERE l.type = ? AND l.status = 'APPROVED' AND (" +
                     "l.title LIKE ? ESCAPE '\\\\' OR f.airline_name LIKE ? ESCAPE '\\\\' OR f.flight_number LIKE ? ESCAPE '\\\\' " +
                     "OR f.origin LIKE ? ESCAPE '\\\\' OR f.destination LIKE ? ESCAPE '\\\\' OR h.city LIKE ? ESCAPE '\\\\' " +
                     "OR c.pickup_city LIKE ? ESCAPE '\\\\' OR c.car_type LIKE ? ESCAPE '\\\\')";
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, type.name());
            stmt.setString(2, kw);
            stmt.setString(3, kw);
            stmt.setString(4, kw);
            stmt.setString(5, kw);
            stmt.setString(6, kw);
            stmt.setString(7, kw);
            stmt.setString(8, kw);
            stmt.setString(9, kw);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error searching approved listings", e);
        }
        return listings;
    }

    /** Searches approved flights optionally filtered by origin, destination, and departure date. */
    public List<FlightListing> searchApprovedFlights(String origin, String destination, LocalDate departureDate) {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
            .append("WHERE l.type = 'FLIGHT' AND l.status = 'APPROVED' ");

        List<Object> params = new ArrayList<>();
        if (origin != null && !origin.trim().isEmpty()) {
            sql.append("AND LOWER(f.origin) LIKE LOWER(?) ESCAPE '\\\\' ");
            params.add("%" + DBConnection.escapeLike(origin.trim()) + "%");
        }
        if (destination != null && !destination.trim().isEmpty()) {
            sql.append("AND LOWER(f.destination) LIKE LOWER(?) ESCAPE '\\\\' ");
            params.add("%" + DBConnection.escapeLike(destination.trim()) + "%");
        }
        if (departureDate != null) {
            sql.append("AND DATE(f.departure_time) = ? ");
            params.add(Date.valueOf(departureDate));
        } else {
            sql.append("AND f.departure_time >= NOW() ");
        }
        sql.append("ORDER BY f.departure_time ASC");

        List<FlightListing> flights = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Date d) {
                    stmt.setDate(i + 1, d);
                } else {
                    stmt.setString(i + 1, p.toString());
                }
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Listing mapped = mapListing(rs);
                    if (mapped instanceof FlightListing fl) {
                        flights.add(fl);
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error searching approved flights", e);
        }
        return flights;
    }

    /** Searches approved rental cars optionally filtered by pickup city and car type. */
    public List<CarListing> searchApprovedCars(String pickupCity, String carType) {
        StringBuilder sql = new StringBuilder(BASE_SELECT)
            .append("WHERE l.type = 'CAR' AND l.status = 'APPROVED' ");

        List<String> params = new ArrayList<>();
        if (pickupCity != null && !pickupCity.trim().isEmpty()) {
            sql.append("AND LOWER(c.pickup_city) LIKE LOWER(?) ESCAPE '\\\\' ");
            params.add("%" + DBConnection.escapeLike(pickupCity.trim()) + "%");
        }
        if (carType != null && !carType.trim().isEmpty()) {
            sql.append("AND LOWER(c.car_type) LIKE LOWER(?) ESCAPE '\\\\' ");
            params.add("%" + DBConnection.escapeLike(carType.trim()) + "%");
        }
        sql.append("ORDER BY l.price ASC, l.id DESC");

        List<CarListing> cars = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Listing mapped = mapListing(rs);
                    if (mapped instanceof CarListing cl) {
                        cars.add(cl);
                    }
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error searching approved rental cars", e);
        }
        return cars;
    }

    @Override
    public void update(Listing listing) {
        String sql = "UPDATE listings SET title = ?, price = ?, available_count = ?, status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, listing.getTitle());
            stmt.setDouble(2, listing.getPrice());
            stmt.setInt(3, listing.getAvailableCount());
            stmt.setString(4, listing.getStatus().name());
            stmt.setInt(5, listing.getId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating listing", e);
        }
    }

    public void updateStatus(int id, ListingStatus status) {
        String sql = "UPDATE listings SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status.name());
            stmt.setInt(2, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating listing status", e);
        }
    }

    // Decrement availability inside an active booking transaction
    public void decreaseAvailability(int id, Connection conn) throws SQLException {
        String sql = "UPDATE listings SET available_count = available_count - 1 WHERE id = ? AND available_count > 0";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            int rows = stmt.executeUpdate();
            if (rows == 0) throw new SQLException("No availability left");
        }
    }

    // Restore availability when a booking is cancelled
    public void increaseAvailability(int id, Connection conn) throws SQLException {
        String sql = "UPDATE listings SET available_count = available_count + 1 WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            int rows = stmt.executeUpdate();
            if (rows == 0) throw new SQLException("Listing not found for availability restore");
        }
    }

    // Lock the listing row with FOR UPDATE so concurrent requests cannot overbook
    public Listing findByIdForUpdate(int id, Connection conn) throws SQLException {
        String sql = BASE_SELECT + "WHERE l.id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapListing(rs);
            }
        }
        return null;
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM listings WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting listing", e);
        }
    }

    private List<Listing> findListings(String query) {
        List<Listing> listings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                listings.add(mapListing(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding listings", e);
        }
        return listings;
    }

    private Listing mapListing(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        int agentId = rs.getInt("agent_id");
        ListingType type = ListingType.valueOf(rs.getString("type"));
        String title = rs.getString("title");
        double price = rs.getDouble("price");
        int count = rs.getInt("available_count");
        ListingStatus status = ListingStatus.valueOf(rs.getString("status"));

        if (type == ListingType.FLIGHT) {
            Timestamp depTs = rs.getTimestamp("departure_time");
            Timestamp arrTs = rs.getTimestamp("arrival_time");
            LocalDateTime dep = depTs != null ? depTs.toLocalDateTime() : null;
            LocalDateTime arr = arrTs != null ? arrTs.toLocalDateTime() : null;
            return new FlightListing(
                id, agentId, title, price, count, status,
                rs.getString("airline_name"),
                rs.getString("flight_number"),
                rs.getString("origin"),
                rs.getString("destination"),
                dep, arr
            );
        } else if (type == ListingType.HOTEL) {
            return new HotelListing(id, agentId, title, price, count, status, rs.getString("h_city"));
        } else if (type == ListingType.CAR) {
            return new CarListing(id, agentId, title, price, count, status, rs.getString("pickup_city"), rs.getString("car_type"));
        }
        throw new DataAccessException("Unknown listing type: " + type);
    }
}
