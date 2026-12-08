package com.dosemate.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidatorTest {

    @Test
    public void strongPassword_needsLengthLetterAndDigit() {
        assertTrue(Validator.isStrongPassword("health2026"));
        assertTrue(Validator.isStrongPassword("A1bcdefg"));
        assertFalse(Validator.isStrongPassword("short1"));      // too short
        assertFalse(Validator.isStrongPassword("onlyletters")); // no digit
        assertFalse(Validator.isStrongPassword("12345678"));    // no letter
        assertFalse(Validator.isStrongPassword(null));
    }

    @Test
    public void parseIntOrNeg_handlesBadInput() {
        assertEquals(30, Validator.parseIntOrNeg("30"));
        assertEquals(7, Validator.parseIntOrNeg(" 7 "));
        assertEquals(-1, Validator.parseIntOrNeg(""));
        assertEquals(-1, Validator.parseIntOrNeg("abc"));
        assertEquals(-1, Validator.parseIntOrNeg(null));
    }
}
