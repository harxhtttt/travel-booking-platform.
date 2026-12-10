package com.travel.service;

import com.travel.dao.UserDao;
import com.travel.exception.InvalidBookingException;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.*;
import com.travel.util.DBConnection;
import com.travel.util.PasswordUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class MessageServiceTest {

    private final UserDao userDao = new UserDao();
    private final MessageService messageService = new MessageService();

    private Traveler traveler1;
    private Traveler traveler2;
    private TravelAgent agent1;
    private TravelAgent agent2;
    private Admin admin;

    @BeforeEach
    public void setup() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String hash = PasswordUtil.hashPassword("Test@123");

        traveler1 = new Traveler(0, "Msg Traveler 1", "msg-t1-" + suffix + "@example.com", hash);
        userDao.save(traveler1);

        traveler2 = new Traveler(0, "Msg Traveler 2", "msg-t2-" + suffix + "@example.com", hash);
        userDao.save(traveler2);

        agent1 = new TravelAgent(0, "Msg Agent 1", "msg-a1-" + suffix + "@example.com", hash);
        userDao.save(agent1);

        agent2 = new TravelAgent(0, "Msg Agent 2", "msg-a2-" + suffix + "@example.com", hash);
        userDao.save(agent2);

        admin = new Admin(0, "Msg Admin", "msg-adm-" + suffix + "@example.com", hash);
        userDao.save(admin);
    }

    @AfterEach
    public void cleanup() throws SQLException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            for (User u : new User[]{traveler1, traveler2, agent1, agent2, admin}) {
                if (u != null && u.getId() > 0) {
                    stmt.setInt(1, u.getId());
                    stmt.executeUpdate();
                }
            }
        }
    }

    @Test
    public void testTravelerAgentConversationReadUnreadAndSummaries() throws TravelException {
        Message sent = messageService.sendMessage(traveler1, agent1.getId(), "Hello Agent, is airport transfer included?");
        assertTrue(sent.getId() > 0);
        assertFalse(sent.isRead());

        // Agent has 1 unread message
        assertEquals(1, messageService.getTotalUnreadCount(agent1.getId()));
        assertEquals(0, messageService.getTotalUnreadCount(traveler1.getId()));

        // Agent views conversation without marking read first -> still unread
        List<Message> peek = messageService.getConversation(agent1, traveler1.getId(), false);
        assertEquals(1, peek.size());
        assertFalse(peek.get(0).isRead());

        // Agent opens conversation with markAsRead = true -> clears unread count
        List<Message> opened = messageService.getConversation(agent1, traveler1.getId(), true);
        assertEquals(1, opened.size());
        assertEquals(0, messageService.getTotalUnreadCount(agent1.getId()));

        // Agent replies -> Traveler sees unread count = 1
        messageService.sendMessage(agent1, traveler1.getId(), "Yes, complimentary pickup is included.");
        assertEquals(1, messageService.getTotalUnreadCount(traveler1.getId()));

        List<ConversationSummary> travelerConvs = messageService.getConversations(traveler1);
        ConversationSummary agentSummary = travelerConvs.stream()
            .filter(c -> c.getPartnerId() == agent1.getId())
            .findFirst()
            .orElseThrow();
        assertEquals(1, agentSummary.getUnreadCount());
        assertEquals("Yes, complimentary pickup is included.", agentSummary.getLastMessage());

        // Traveler opens conversation -> message marked read
        List<Message> fullThread = messageService.getConversation(traveler1, agent1.getId(), true);
        assertEquals(2, fullThread.size());
        assertTrue(fullThread.get(0).isRead());
        assertEquals(0, messageService.getTotalUnreadCount(traveler1.getId()));
    }

    @Test
    public void testPrivacyAuthorizationAndInputValidation() {
        // Traveler cannot message another traveler; Agent cannot message another agent; Admin cannot access private chats
        assertThrows(UnauthorizedActionException.class, () ->
            messageService.sendMessage(traveler1, traveler2.getId(), "Hi traveler")
        );
        assertThrows(UnauthorizedActionException.class, () ->
            messageService.sendMessage(agent1, agent2.getId(), "Hi agent")
        );
        assertThrows(UnauthorizedActionException.class, () ->
            messageService.getConversation(admin, traveler1.getId(), false)
        );
        assertThrows(UnauthorizedActionException.class, () ->
            messageService.sendMessage(admin, agent1.getId(), "Admin message")
        );

        // Input validation
        assertThrows(InvalidBookingException.class, () ->
            messageService.sendMessage(traveler1, agent1.getId(), "   ")
        );
        assertThrows(InvalidBookingException.class, () ->
            messageService.sendMessage(traveler1, agent1.getId(), "x".repeat(2001))
        );

        // Deactivated partner cannot receive messages
        userDao.delete(agent2.getId());
        assertThrows(UnauthorizedActionException.class, () ->
            messageService.sendMessage(traveler1, agent2.getId(), "Are you active?")
        );
    }
}
