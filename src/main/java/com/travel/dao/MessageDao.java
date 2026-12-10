package com.travel.dao;

import com.travel.exception.DataAccessException;
import com.travel.model.Message;
import com.travel.util.DBConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** DAO for persisting and querying direct messages and read/unread state. */
public class MessageDao {

    public void save(Message message) {
        String sql = "INSERT INTO messages (sender_id, receiver_id, content, is_read, sent_at) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, message.getSenderId());
            stmt.setInt(2, message.getReceiverId());
            stmt.setString(3, message.getContent());
            stmt.setBoolean(4, message.isRead());
            LocalDateTime sentAt = message.getSentAt() != null ? message.getSentAt() : LocalDateTime.now();
            stmt.setTimestamp(5, Timestamp.valueOf(sentAt));
            stmt.executeUpdate();
            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) message.setId(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error saving message", e);
        }
    }

    public List<Message> findConversation(int user1Id, int user2Id) {
        String sql = "SELECT m.*, su.name AS sender_name, ru.name AS receiver_name " +
                     "FROM messages m " +
                     "JOIN users su ON m.sender_id = su.id " +
                     "JOIN users ru ON m.receiver_id = ru.id " +
                     "WHERE (m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?) " +
                     "ORDER BY m.sent_at ASC, m.id ASC";
        List<Message> messages = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, user1Id);
            stmt.setInt(2, user2Id);
            stmt.setInt(3, user2Id);
            stmt.setInt(4, user1Id);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapMessage(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding conversation messages", e);
        }
        return messages;
    }

    public Message findLatestMessageBetween(int user1Id, int user2Id) {
        String sql = "SELECT m.*, su.name AS sender_name, ru.name AS receiver_name " +
                     "FROM messages m " +
                     "JOIN users su ON m.sender_id = su.id " +
                     "JOIN users ru ON m.receiver_id = ru.id " +
                     "WHERE (m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?) " +
                     "ORDER BY m.sent_at DESC, m.id DESC LIMIT 1";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, user1Id);
            stmt.setInt(2, user2Id);
            stmt.setInt(3, user2Id);
            stmt.setInt(4, user1Id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapMessage(rs);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error finding latest message", e);
        }
        return null;
    }

    public int markConversationAsRead(int readerId, int partnerId) {
        String sql = "UPDATE messages SET is_read = TRUE WHERE receiver_id = ? AND sender_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, readerId);
            stmt.setInt(2, partnerId);
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Error marking messages as read", e);
        }
    }

    public int countTotalUnread(int userId) {
        String sql = "SELECT COUNT(*) FROM messages WHERE receiver_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error counting unread messages", e);
        }
        return 0;
    }

    public int countUnreadFromPartner(int receiverId, int senderId) {
        String sql = "SELECT COUNT(*) FROM messages WHERE receiver_id = ? AND sender_id = ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, receiverId);
            stmt.setInt(2, senderId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error counting unread messages from partner", e);
        }
        return 0;
    }

    private Message mapMessage(ResultSet rs) throws SQLException {
        Timestamp sentTs = rs.getTimestamp("sent_at");
        return new Message(
            rs.getInt("id"),
            rs.getInt("sender_id"),
            rs.getInt("receiver_id"),
            rs.getString("sender_name"),
            rs.getString("receiver_name"),
            rs.getString("content"),
            rs.getBoolean("is_read"),
            sentTs != null ? sentTs.toLocalDateTime() : LocalDateTime.now()
        );
    }
}
