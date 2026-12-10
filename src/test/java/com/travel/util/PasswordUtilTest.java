package com.travel.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordUtilTest {

    @Test
    public void testHashAndVerifySuccess() {
        String hash = PasswordUtil.hashPassword("Secret@123");
        assertNotNull(hash);
        assertTrue(hash.contains(":"));
        assertTrue(PasswordUtil.verifyPassword("Secret@123", hash));
        assertFalse(PasswordUtil.verifyPassword("WrongPass", hash));
    }

    @Test
    public void testVerifyHandlesNullAndMalformedHashesSafely() {
        assertFalse(PasswordUtil.verifyPassword(null, "abc:def"));
        assertFalse(PasswordUtil.verifyPassword("Secret@123", null));
        assertFalse(PasswordUtil.verifyPassword("Secret@123", "REPLACE_WITH_GENERATED_HASH"));
        assertFalse(PasswordUtil.verifyPassword("Secret@123", "not!valid:base64!"));
    }

    @Test
    public void testHashRejectsEmptyPassword() {
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(""));
        assertThrows(IllegalArgumentException.class, () -> PasswordUtil.hashPassword(null));
    }
}
