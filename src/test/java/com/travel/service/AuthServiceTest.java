package com.travel.service;

import com.travel.dao.UserDao;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.User;
import com.travel.util.DBConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class AuthServiceTest {

    private final AuthService authService = new AuthService();
    private final UserDao userDao = new UserDao();
    private final List<Integer> createdUserIds = new ArrayList<>();

    @AfterEach
    public void cleanup() throws SQLException {
        if (createdUserIds.isEmpty()) return;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("DELETE FROM users WHERE id = ?")) {
            for (int id : createdUserIds) {
                stmt.setInt(1, id);
                stmt.executeUpdate();
            }
        }
        createdUserIds.clear();
    }

    @Test
    public void testRegisterAndLoginActiveUser() throws TravelException {
        String email = "test-" + UUID.randomUUID() + "@example.com";
        User registered = authService.register("Test Traveler", email, "Pass@123");
        assertTrue(registered.getId() > 0);
        createdUserIds.add(registered.getId());

        User loggedIn = authService.login(email, "Pass@123");
        assertEquals(registered.getId(), loggedIn.getId());
        assertTrue(loggedIn.isActive());
    }

    @Test
    public void testDeactivatedUserCannotLogIn() throws TravelException {
        String email = "deact-" + UUID.randomUUID() + "@example.com";
        User registered = authService.register("Deactivated User", email, "Pass@123");
        createdUserIds.add(registered.getId());

        userDao.delete(registered.getId()); // sets active = false

        UnauthorizedActionException ex = assertThrows(UnauthorizedActionException.class, () ->
            authService.login(email, "Pass@123")
        );
        assertTrue(ex.getMessage().toLowerCase().contains("deactivated"));
    }

    @Test
    public void testDuplicateEmailAndInvalidInputsRejected() throws TravelException {
        String email = "dup-" + UUID.randomUUID() + "@example.com";
        User registered = authService.register("Valid User", email, "Pass@123");
        createdUserIds.add(registered.getId());

        assertThrows(TravelException.class, () -> authService.register("Another", email, "Pass@123"));
        assertThrows(TravelException.class, () -> authService.register("A", "bad-email", "Pass@123"));
        assertThrows(TravelException.class, () -> authService.register("Valid Name", "ok@example.com", "123"));
        assertThrows(UnauthorizedActionException.class, () -> authService.login(email, "WrongPass"));
    }
}
