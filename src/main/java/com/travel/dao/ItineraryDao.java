package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.Booking;
import com.travel.model.BookingStatus;
import com.travel.model.Itinerary;
import com.travel.model.ItineraryActivity;
import com.travel.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** DAO for itineraries, day-wise activities, and booking associations. */
public class ItineraryDao {

    public void save(Itinerary itinerary) {
        String sql = "INSERT INTO itineraries (traveler_id, name, destination, start_date, end_date, estimated_budget, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, itinerary.getTravelerId());
            stmt.setString(2, itinerary.getName());
            stmt.setString(3, itinerary.getDestination());
            stmt.setDate(4, Date.valueOf(itinerary.getStartDate()));
            stmt.setDate(5, Date.valueOf(itinerary.getEndDate()));
            stmt.setDouble(6, itinerary.getEstimatedBudget());
            LocalDateTime created = itinerary.getCreatedAt() != null ? itinerary.getCreatedAt() : LocalDateTime.now();
            stmt.setTimestamp(7, Timestamp.valueOf(created));
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) itinerary.setId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving itinerary", e);
        }
    }

    public Itinerary findById(int id) {
        String sql = "SELECT * FROM itineraries WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapItinerary(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding itinerary by id", e);
        }
        return null;
    }

    public List<Itinerary> findByTraveler(int travelerId) {
        String sql = "SELECT * FROM itineraries WHERE traveler_id = ? ORDER BY start_date ASC, id DESC";
        List<Itinerary> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, travelerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) list.add(mapItinerary(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding itineraries by traveler", e);
        }
        return list;
    }

    public void update(Itinerary itinerary) {
        String sql = "UPDATE itineraries SET name = ?, destination = ?, start_date = ?, end_date = ?, estimated_budget = ? " +
                     "WHERE id = ? AND traveler_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, itinerary.getName());
            stmt.setString(2, itinerary.getDestination());
            stmt.setDate(3, Date.valueOf(itinerary.getStartDate()));
            stmt.setDate(4, Date.valueOf(itinerary.getEndDate()));
            stmt.setDouble(5, itinerary.getEstimatedBudget());
            stmt.setInt(6, itinerary.getId());
            stmt.setInt(7, itinerary.getTravelerId());
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating itinerary", e);
        }
    }

    public void delete(int id, int travelerId) {
        String sql = "DELETE FROM itineraries WHERE id = ? AND traveler_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            stmt.setInt(2, travelerId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting itinerary", e);
        }
    }

    public void addActivity(ItineraryActivity activity) {
        String sql = "INSERT INTO itinerary_activities (itinerary_id, day_number, activity_time, location, description, estimated_expense) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, activity.getItineraryId());
            stmt.setInt(2, activity.getDayNumber());
            if (activity.getActivityTime() != null) {
                stmt.setTime(3, Time.valueOf(activity.getActivityTime()));
            } else {
                stmt.setNull(3, Types.TIME);
            }
            stmt.setString(4, activity.getLocation());
            stmt.setString(5, activity.getDescription());
            stmt.setDouble(6, activity.getEstimatedExpense());
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) activity.setId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving itinerary activity", e);
        }
    }

    public List<ItineraryActivity> findActivitiesByItinerary(int itineraryId) {
        String sql = "SELECT * FROM itinerary_activities WHERE itinerary_id = ? " +
                     "ORDER BY day_number ASC, activity_time IS NULL ASC, activity_time ASC, id ASC";
        List<ItineraryActivity> activities = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, itineraryId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Time t = rs.getTime("activity_time");
                    LocalTime time = t != null ? t.toLocalTime() : null;
                    activities.add(new ItineraryActivity(
                        rs.getInt("id"),
                        rs.getInt("itinerary_id"),
                        rs.getInt("day_number"),
                        time,
                        rs.getString("location"),
                        rs.getString("description"),
                        rs.getDouble("estimated_expense")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding itinerary activities", e);
        }
        return activities;
    }

    public void deleteActivity(int activityId, int itineraryId) {
        String sql = "DELETE FROM itinerary_activities WHERE id = ? AND itinerary_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, activityId);
            stmt.setInt(2, itineraryId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting itinerary activity", e);
        }
    }

    public boolean isBookingLinked(int itineraryId, int bookingId) {
        String sql = "SELECT 1 FROM itinerary_items WHERE itinerary_id = ? AND booking_id = ? LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, itineraryId);
            stmt.setInt(2, bookingId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error checking itinerary booking link", e);
        }
    }

    public void linkBooking(int itineraryId, int bookingId) {
        String sql = "INSERT IGNORE INTO itinerary_items (itinerary_id, booking_id) VALUES (?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, itineraryId);
            stmt.setInt(2, bookingId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error linking booking to itinerary", e);
        }
    }

    public void unlinkBooking(int itineraryId, int bookingId) {
        String sql = "DELETE FROM itinerary_items WHERE itinerary_id = ? AND booking_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, itineraryId);
            stmt.setInt(2, bookingId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error unlinking booking from itinerary", e);
        }
    }

    public List<Booking> findLinkedBookings(int itineraryId) {
        String sql = "SELECT DISTINCT b.* FROM bookings b " +
                     "JOIN itinerary_items ii ON b.id = ii.booking_id " +
                     "WHERE ii.itinerary_id = ? ORDER BY b.start_date ASC, b.id ASC";
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, itineraryId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Booking(
                        rs.getInt("id"),
                        rs.getInt("traveler_id"),
                        rs.getInt("listing_id"),
                        BookingStatus.valueOf(rs.getString("status")),
                        rs.getDate("start_date").toLocalDate(),
                        rs.getDate("end_date").toLocalDate(),
                        rs.getDouble("total_price"),
                        rs.getTimestamp("booked_at").toLocalDateTime()
                    ));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding linked bookings", e);
        }
        return list;
    }

    private Itinerary mapItinerary(ResultSet rs) throws SQLException {
        Date sDate = rs.getDate("start_date");
        Date eDate = rs.getDate("end_date");
        Timestamp createdTs = rs.getTimestamp("created_at");
        LocalDate start = sDate != null ? sDate.toLocalDate() : LocalDate.now();
        LocalDate end = eDate != null ? eDate.toLocalDate() : start;
        LocalDateTime created = createdTs != null ? createdTs.toLocalDateTime() : LocalDateTime.now();

        return new Itinerary(
            rs.getInt("id"),
            rs.getInt("traveler_id"),
            rs.getString("name"),
            rs.getString("destination"),
            start,
            end,
            rs.getDouble("estimated_budget"),
            created
        );
    }
}
