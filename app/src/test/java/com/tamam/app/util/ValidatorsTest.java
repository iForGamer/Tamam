package com.tamam.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ValidatorsTest {

    @Test
    public void namesMustNotBeBlank() {
        assertTrue(Validators.isValidName("Ahmed"));
        assertFalse(Validators.isValidName("   "));
        assertFalse(Validators.isValidName(null));
    }

    @Test
    public void phoneSeparatorsAreRemoved() {
        assertEquals("+966501234567", Validators.normalizePhone(" +966 (50) 123-4567 "));
    }

    @Test
    public void arabicDigitsBecomeLatinDigits() {
        assertEquals("0501234567", Validators.normalizePhone("٠٥٠١٢٣٤٥٦٧"));
    }

    @Test
    public void phoneNumbersNeedSevenDigits() {
        assertTrue(Validators.isValidPhone("5551234"));
        assertFalse(Validators.isValidPhone("555123"));
        assertFalse(Validators.isValidPhone("555-12ab"));
        assertFalse(Validators.isValidPhone("1234567890123456"));
        assertFalse(Validators.isValidPhone(""));
    }

    @Test
    public void pinHasExactlyFourDigits() {
        assertTrue(Validators.isValidPin("0420"));
        assertFalse(Validators.isValidPin("123"));
        assertFalse(Validators.isValidPin("12345"));
        assertFalse(Validators.isValidPin("12a4"));
    }

    @Test
    public void deadlineMayNotCrossMidnight() {
        assertTrue(Validators.isDeadlineWithinDay("09:00", 120));
        assertTrue(Validators.isDeadlineWithinDay("21:59", 120));
        assertFalse(Validators.isDeadlineWithinDay("22:00", 120));
        assertFalse(Validators.isDeadlineWithinDay("25:00", 30));
    }

    @Test
    public void endDateCannotBeBeforeStartDate() {
        assertTrue(Validators.isValidDateRange("2026-11-01", null));
        assertTrue(Validators.isValidDateRange("2026-11-01", "2026-11-01"));
        assertFalse(Validators.isValidDateRange("2026-11-02", "2026-11-01"));
        assertFalse(Validators.isValidDateRange("2026-13-01", null));
    }
}
