package com.travel.util;

import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/** Generates and validates per-session CSRF tokens using constant-time comparison. */
public final class CsrfUtil {
    public static final String CSRF_TOKEN_ATTR = "csrfToken";
    public static final String CSRF_PARAM = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfUtil() {}

    public static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String getOrCreateToken(HttpSession session) {
        Object existing = session.getAttribute(CSRF_TOKEN_ATTR);
        if (existing instanceof String token && !token.isEmpty()) {
            return token;
        }
        String token = generateToken();
        session.setAttribute(CSRF_TOKEN_ATTR, token);
        return token;
    }

    public static boolean isValid(HttpSession session, String submittedToken) {
        if (session == null || submittedToken == null || submittedToken.isEmpty()) {
            return false;
        }
        Object sessionTokenObj = session.getAttribute(CSRF_TOKEN_ATTR);
        if (!(sessionTokenObj instanceof String sessionToken) || sessionToken.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(
            sessionToken.getBytes(StandardCharsets.UTF_8),
            submittedToken.getBytes(StandardCharsets.UTF_8)
        );
    }
}
