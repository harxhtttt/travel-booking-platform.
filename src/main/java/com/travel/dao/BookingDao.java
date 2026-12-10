package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.AdminBookingView;
import com.travel.model.AgentBookingView;
import com.travel.model.Booking;
import com.travel.model.BookingStatus;
import com.travel.model.ListingType;
import com.travel.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO for Booking entities and Agent booking views. */
public class BookingDao implements Repository<Booking> {

    @Override
    public void save(Booking booking) {
        try (Connection conn = DBConnection.getConnection()) {
            save(booking, conn);
        } catch (SQLException e) {
            throw new DataAccessException("Error saving booking", e);
        }
    }

    public void save(Booking booking, Connection conn) throws SQLException {
        String sql = "INSERT INTO bookings (traveler_id, listing_id, status, start_date, end_date, total_price, booked_at) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, booking.getTravelerId());
            stmt.setInt(2, booking.getListingId());
            stmt.setString(3, booking.getStatus().name());
            stmt.setDate(4, Date.valueOf(booking.getStartDate()));
            stmt.setDate(5, Date.valueOf(booking.getEndDate()));
            stmt.setDouble(6, booking.getTotalPrice());
            stmt.setTimestamp(7, Timestamp.valueOf(booking.getBookedAt()));
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) booking.setId(rs.getInt(1));
            }
        }
    }

    @Override
    public Booking findById(int id) {
        String sql = "SELECT * FROM bookings WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapBooking(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding booking by id", e);
        }
        return null;
    }

    public Booking findByIdForUpdate(int id, Connection conn) throws SQLException {
        String sql = "SELECT * FROM bookings WHERE id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapBooking(rs);
            }
        }
        return null;
    }

    // Check for overlapping active bookings so the same traveler cannot double-book dates
    public boolean hasOverlappingActiveBooking(int travelerId, int listingId, java.time.LocalDate startDate, java.time.LocalDate endDate, Connection conn) throws SQLException {
        String sql = "SELECT 1 FROM bookings WHERE traveler_id = ? AND listing_id = ? AND status <> 'CANCELLED' " +
                     "AND ((start_date < ? AND end_date > ?) OR (start_date = end_date AND start_date BETWEEN ? AND ?)) LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, travelerId);
            stmt.setInt(2, listingId);
            stmt.setDate(3, Date.valueOf(endDate));
            stmt.setDate(4, Date.valueOf(startDate));
            stmt.setDate(5, Date.valueOf(startDate));
            stmt.setDate(6, Date.valueOf(endDate));
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int countActiveBookingsByTraveler(int travelerId, Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM bookings WHERE traveler_id = ? AND status <> 'CANCELLED'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, travelerId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        return 0;
    }

    @Override
    public List<Booking> findAll() {
        return findBookings("SELECT * FROM bookings");
    }

    public List<Booking> findByTraveler(int travelerId) {
        String sql = "SELECT * FROM bookings WHERE traveler_id = ? ORDER BY booked_at DESC, id DESC";
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, travelerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapBooking(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding bookings by traveler", e);
        }
        return list;
    }

    public List<Booking> findByAgent(int agentId) {
        String sql = "SELECT b.* FROM bookings b JOIN listings l ON b.listing_id = l.id WHERE l.agent_id = ?";
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, agentId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapBooking(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding bookings by agent", e);
        }
        return list;
    }

    /** Queries bookings associated with an agent's listings, with optional keyword, status, and service type filters. */
    public List<AgentBookingView> findAgentBookingViews(int agentId, String keyword, BookingStatus statusFilter, ListingType typeFilter) {
        StringBuilder sql = new StringBuilder(
            "SELECT b.id AS booking_id, b.traveler_id, u.name AS traveler_name, u.email AS traveler_email, " +
            "b.listing_id, l.title AS listing_title, l.type AS listing_type, " +
            "b.status, b.start_date, b.end_date, b.total_price, b.booked_at " +
            "FROM bookings b " +
            "JOIN listings l ON b.listing_id = l.id " +
            "JOIN users u ON b.traveler_id = u.id " +
            "WHERE l.agent_id = ? "
        );

        List<Object> params = new ArrayList<>();
        params.add(agentId);

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + DBConnection.escapeLike(keyword.trim()) + "%";
            sql.append("AND (LOWER(u.name) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(u.email) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(l.title) LIKE LOWER(?) ESCAPE '\\\\' OR CAST(b.id AS CHAR) LIKE ?) ");
            params.add(kw);
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (statusFilter != null) {
            sql.append("AND b.status = ? ");
            params.add(statusFilter.name());
        }
        if (typeFilter != null) {
            sql.append("AND l.type = ? ");
            params.add(typeFilter.name());
        }
        sql.append("ORDER BY b.booked_at DESC, b.id DESC");

        List<AgentBookingView> views = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Integer val) stmt.setInt(i + 1, val);
                else stmt.setString(i + 1, p.toString());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp bookedTs = rs.getTimestamp("booked_at");
                    views.add(new AgentBookingView(
                        rs.getInt("booking_id"),
                        rs.getInt("traveler_id"),
                        rs.getString("traveler_name"),
                        rs.getString("traveler_email"),
                        rs.getInt("listing_id"),
                        rs.getString("listing_title"),
                        ListingType.valueOf(rs.getString("listing_type")),
                        BookingStatus.valueOf(rs.getString("status")),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate(),
                        rs.getDouble("total_price"),
                        bookedTs != null ? bookedTs.toLocalDateTime() : null
                    ));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding filtered bookings by agent", e);
        }
        return views;
    }

    /** Queries all platform bookings joined with traveler, agent, and listing details for Admin oversight. */
    public List<AdminBookingView> findAllBookingViews(String keyword, BookingStatus statusFilter, ListingType typeFilter) {
        StringBuilder sql = new StringBuilder(
            "SELECT b.id AS booking_id, b.traveler_id, t.name AS traveler_name, t.email AS traveler_email, " +
            "l.agent_id, a.name AS agent_name, b.listing_id, l.title AS listing_title, l.type AS listing_type, " +
            "b.status, b.start_date, b.end_date, b.total_price, b.booked_at " +
            "FROM bookings b " +
            "JOIN listings l ON b.listing_id = l.id " +
            "JOIN users t ON b.traveler_id = t.id " +
            "JOIN users a ON l.agent_id = a.id " +
            "WHERE 1=1 "
        );

        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + DBConnection.escapeLike(keyword.trim()) + "%";
            sql.append("AND (LOWER(t.name) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(t.email) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(a.name) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(l.title) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR CAST(b.id AS CHAR) LIKE ?) ");
            for (int i = 0; i < 5; i++) params.add(kw);
        }
        if (statusFilter != null) {
            sql.append("AND b.status = ? ");
            params.add(statusFilter.name());
        }
        if (typeFilter != null) {
            sql.append("AND l.type = ? ");
            params.add(typeFilter.name());
        }
        sql.append("ORDER BY b.booked_at DESC, b.id DESC");

        List<AdminBookingView> views = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                stmt.setString(i + 1, params.get(i).toString());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Timestamp bookedTs = rs.getTimestamp("booked_at");
                    views.add(new AdminBookingView(
                        rs.getInt("booking_id"),
                        rs.getInt("traveler_id"),
                        rs.getString("traveler_name"),
                        rs.getString("traveler_email"),
                        rs.getInt("agent_id"),
                        rs.getString("agent_name"),
                        rs.getInt("listing_id"),
                        rs.getString("listing_title"),
                        ListingType.valueOf(rs.getString("listing_type")),
                        BookingStatus.valueOf(rs.getString("status")),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate(),
                        rs.getDouble("total_price"),
                        bookedTs != null ? bookedTs.toLocalDateTime() : null
                    ));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding platform bookings", e);
        }
        return views;
    }

    @Override
    public void update(Booking booking) {
        try (Connection conn = DBConnection.getConnection()) {
            update(booking, conn);
        } catch (SQLException e) {
            throw new DataAccessException("Error updating booking", e);
        }
    }

    public void update(Booking booking, Connection conn) throws SQLException {
        String sql = "UPDATE bookings SET status = ?, start_date = ?, end_date = ?, total_price = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, booking.getStatus().name());
            stmt.setDate(2, Date.valueOf(booking.getStartDate()));
            stmt.setDate(3, Date.valueOf(booking.getEndDate()));
            stmt.setDouble(4, booking.getTotalPrice());
            stmt.setInt(5, booking.getId());
            stmt.executeUpdate();
        }
    }

    public void updateStatus(int bookingId, BookingStatus status, Connection conn) throws SQLException {
        String sql = "UPDATE bookings SET status = ? WHERE id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, status.name());
            stmt.setInt(2, bookingId);
            int rows = stmt.executeUpdate();
            if (rows == 0) throw new SQLException("Booking not found for status update");
        }
    }

    @Override
    public void delete(int id) {
        String sql = "DELETE FROM bookings WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting booking", e);
        }
    }

    private List<Booking> findBookings(String query) {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) list.add(mapBooking(rs));
        } catch (SQLException e) {
            throw new DataAccessException("Error finding bookings", e);
        }
        return list;
    }

    private Booking mapBooking(ResultSet rs) throws SQLException {
        return new Booking(
            rs.getInt("id"),
            rs.getInt("traveler_id"),
            rs.getInt("listing_id"),
            BookingStatus.valueOf(rs.getString("status")),
            rs.getDate("start_date").toLocalDate(),
            rs.getDate("end_date").toLocalDate(),
            rs.getDouble("total_price"),
            rs.getTimestamp("booked_at").toLocalDateTime()
        );
    }
}
