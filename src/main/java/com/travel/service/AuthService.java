package com.travel.service;

import com.travel.dao.UserDao;
import com.travel.exception.TravelException;
import com.travel.exception.UnauthorizedActionException;
import com.travel.model.Traveler;
import com.travel.model.User;
import com.travel.util.PasswordUtil;

import java.util.regex.Pattern;

/** Handles user registration and authentication with active-status and input validation. */
public class AuthService {
    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDao userDao = new UserDao();

    public User register(String name, String email, String password) throws TravelException {
        String trimmedName = name == null ? "" : name.trim();
        String trimmedEmail = email == null ? "" : email.trim().toLowerCase();

        // Validate user name, email format, password length, and duplicate accounts
        if (trimmedName.length() < 2 || trimmedName.length() > 100) {
            throw new TravelException("Name must be between 2 and 100 characters.");
        }
        if (trimmedEmail.isEmpty() || trimmedEmail.length() > 100 || !EMAIL_PATTERN.matcher(trimmedEmail).matches()) {
            throw new TravelException("Please provide a valid email address.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH || password.length() > 128) {
            throw new TravelException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (userDao.findByEmail(trimmedEmail) != null) {
            throw new TravelException("Email already registered.");
        }

        String hash = PasswordUtil.hashPassword(password);
        Traveler traveler = new Traveler(0, trimmedName, trimmedEmail, hash);
        userDao.save(traveler);
        return traveler;
    }

    public User login(String email, String password) throws UnauthorizedActionException {
        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new UnauthorizedActionException("Email and password are required.");
        }

        // Verify user exists, password matches, and account is not deactivated
        User user = userDao.findByEmail(email.trim());
        if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new UnauthorizedActionException("Invalid email or password.");
        }
        if (!user.isActive()) {
            throw new UnauthorizedActionException("Your account is deactivated. Please contact support.");
        }
        return user;
    }
}
