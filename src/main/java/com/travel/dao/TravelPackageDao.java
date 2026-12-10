package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.Listing;
import com.travel.model.TravelPackage;
import com.travel.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** DAO for managing agent-owned travel packages and linked listing items. */
public class TravelPackageDao {
    private final ListingDao listingDao = new ListingDao();

    public void save(TravelPackage pkg, List<Integer> listingIds) {
        // Save package details and selected listings inside a single transaction
        String sql = "INSERT INTO travel_packages (agent_id, name, destination, description, duration_days, price, active, created_at) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                stmt.setInt(1, pkg.getAgentId());
                stmt.setString(2, pkg.getName());
                stmt.setString(3, pkg.getDestination());
                stmt.setString(4, pkg.getDescription());
                stmt.setInt(5, pkg.getDurationDays());
                stmt.setDouble(6, pkg.getPrice());
                stmt.setBoolean(7, pkg.isActive());
                LocalDateTime created = pkg.getCreatedAt() != null ? pkg.getCreatedAt() : LocalDateTime.now();
                stmt.setTimestamp(8, Timestamp.valueOf(created));
                stmt.executeUpdate();

                try (ResultSet rs = stmt.getGeneratedKeys()) {
                    if (rs.next()) pkg.setId(rs.getInt(1));
                }

                replaceItems(conn, pkg.getId(), listingIds);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving travel package", e);
        }
    }

    public TravelPackage findById(int id) {
        String sql = "SELECT * FROM travel_packages WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    TravelPackage pkg = mapPackage(rs);
                    pkg.setIncludedListings(findListingsForPackage(pkg.getId()));
                    return pkg;
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding travel package", e);
        }
        return null;
    }

    public List<TravelPackage> findByAgentFiltered(int agentId, String keyword, Boolean activeFilter) {
        return findFiltered(agentId, keyword, activeFilter);
    }

    public List<TravelPackage> findAllFiltered(String keyword, Boolean activeFilter) {
        return findFiltered(null, keyword, activeFilter);
    }

    private List<TravelPackage> findFiltered(Integer agentId, String keyword, Boolean activeFilter) {
        StringBuilder sql = new StringBuilder("SELECT * FROM travel_packages WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (agentId != null) {
            sql.append("AND agent_id = ? ");
            params.add(agentId);
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = "%" + DBConnection.escapeLike(keyword.trim()) + "%";
            sql.append("AND (LOWER(name) LIKE LOWER(?) ESCAPE '\\\\' OR LOWER(destination) LIKE LOWER(?) ESCAPE '\\\\' " +
                       "OR LOWER(description) LIKE LOWER(?) ESCAPE '\\\\') ");
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (activeFilter != null) {
            sql.append("AND active = ? ");
            params.add(activeFilter);
        }
        sql.append("ORDER BY id DESC");

        List<TravelPackage> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Integer val) stmt.setInt(i + 1, val);
                else if (p instanceof Boolean b) stmt.setBoolean(i + 1, b);
                else stmt.setString(i + 1, p.toString());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    TravelPackage pkg = mapPackage(rs);
                    pkg.setIncludedListings(findListingsForPackage(pkg.getId()));
                    list.add(pkg);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding travel packages", e);
        }
        return list;
    }

    public void updateActiveStatus(int packageId, boolean active) {
        String sql = "UPDATE travel_packages SET active = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setBoolean(1, active);
            stmt.setInt(2, packageId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error updating travel package status", e);
        }
    }

    public void deleteById(int packageId) {
        String sql = "DELETE FROM travel_packages WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, packageId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting travel package", e);
        }
    }

    public void update(TravelPackage pkg, List<Integer> listingIds) {
        String sql = "UPDATE travel_packages SET name = ?, destination = ?, description = ?, duration_days = ?, price = ?, active = ? " +
                     "WHERE id = ? AND agent_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement stmt = conn.prepareStatement(sql)) {
                stmt.setString(1, pkg.getName());
                stmt.setString(2, pkg.getDestination());
                stmt.setString(3, pkg.getDescription());
                stmt.setInt(4, pkg.getDurationDays());
                stmt.setDouble(5, pkg.getPrice());
                stmt.setBoolean(6, pkg.isActive());
                stmt.setInt(7, pkg.getId());
                stmt.setInt(8, pkg.getAgentId());
                stmt.executeUpdate();

                replaceItems(conn, pkg.getId(), listingIds);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error updating travel package", e);
        }
    }

    public void delete(int packageId, int agentId) {
        String sql = "DELETE FROM travel_packages WHERE id = ? AND agent_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, packageId);
            stmt.setInt(2, agentId);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting travel package", e);
        }
    }

    private void replaceItems(Connection conn, int packageId, List<Integer> listingIds) throws SQLException {
        try (PreparedStatement del = conn.prepareStatement("DELETE FROM travel_package_items WHERE package_id = ?")) {
            del.setInt(1, packageId);
            del.executeUpdate();
        }
        if (listingIds == null || listingIds.isEmpty()) return;

        try (PreparedStatement ins = conn.prepareStatement("INSERT IGNORE INTO travel_package_items (package_id, listing_id) VALUES (?, ?)")) {
            for (Integer lid : listingIds) {
                if (lid != null && lid > 0) {
                    ins.setInt(1, packageId);
                    ins.setInt(2, lid);
                    ins.addBatch();
                }
            }
            ins.executeBatch();
        }
    }

    private List<Listing> findListingsForPackage(int packageId) {
        List<Listing> listings = new ArrayList<>();
        String sql = "SELECT listing_id FROM travel_package_items WHERE package_id = ? ORDER BY listing_id ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, packageId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Listing l = listingDao.findById(rs.getInt("listing_id"));
                    if (l != null) listings.add(l);
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error loading package listings", e);
        }
        return listings;
    }

    private TravelPackage mapPackage(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new TravelPackage(
            rs.getInt("id"),
            rs.getInt("agent_id"),
            rs.getString("name"),
            rs.getString("destination"),
            rs.getString("description"),
            rs.getInt("duration_days"),
            rs.getDouble("price"),
            rs.getBoolean("active"),
            ts != null ? ts.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
