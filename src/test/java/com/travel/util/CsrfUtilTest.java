package com.travel.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CsrfUtilTest {

    @Test
    public void testGenerateTokenProducesUniqueValues() {
        String t1 = CsrfUtil.generateToken();
        String t2 = CsrfUtil.generateToken();
        assertNotNull(t1);
        assertFalse(t1.isEmpty());
        assertNotEquals(t1, t2);
    }

    @Test
    public void testNullSessionOrTokenRejected() {
        assertFalse(CsrfUtil.isValid(null, "some-token"));
    }
}
