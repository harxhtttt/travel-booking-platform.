package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.SystemSetting;
import com.travel.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO for reading and persisting platform settings in the settings table. */
public class SettingsDao {

    public List<SystemSetting> findAll() {
        List<SystemSetting> list = new ArrayList<>();
        String sql = "SELECT * FROM settings ORDER BY setting_key ASC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapSetting(rs));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error loading system settings", e);
        }
        return list;
    }

    public SystemSetting findByKey(String key) {
        String sql = "SELECT * FROM settings WHERE setting_key = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, key);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapSetting(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding setting by key", e);
        }
        return null;
    }

    public void upsert(String key, String value) {
        String sql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?) " +
                     "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, key);
            stmt.setString(2, value);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error saving system setting", e);
        }
    }

    public void deleteByKey(String key) {
        String sql = "DELETE FROM settings WHERE setting_key = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, key);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error deleting system setting", e);
        }
    }

    private SystemSetting mapSetting(ResultSet rs) throws SQLException {
        return new SystemSetting(
            rs.getInt("id"),
            rs.getString("setting_key"),
            rs.getString("setting_value")
        );
    }
}
