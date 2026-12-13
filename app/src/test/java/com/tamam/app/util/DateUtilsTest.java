package com.tamam.app.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class DateUtilsTest {

    @Test
    public void daysAreAddedAcrossMonths() {
        assertEquals("2026-12-01", DateUtils.plusDays("2026-11-30", 1));
        assertEquals("2026-10-31", DateUtils.plusDays("2026-11-01", -1));
    }

    @Test
    public void localTimeSurvivesTheRoundTrip() {
        long time = DateUtils.millisAt("2026-11-27", "00:30");

        assertEquals("2026-11-27", DateUtils.dayOf(time));
        assertEquals("00:30", DateUtils.timeOf(time));
    }

    @Test
    public void timesAreShownInTwelveHourForm() {
        assertEquals("12:30 AM", DateUtils.displayTime("00:30"));
        assertEquals("9:00 AM", DateUtils.displayTime("09:00"));
        assertEquals("12:00 PM", DateUtils.displayTime("12:00"));
        assertEquals("11:45 PM", DateUtils.displayTime("23:45"));
        assertEquals("1:05 PM", DateUtils.displayTime(DateUtils.millisAt("2026-11-27", "13:05")));
    }

    @Test
    public void dayBoundsCoverTheWholeDay() {
        long start = DateUtils.startOfDay("2026-11-27");
        long end = DateUtils.endOfDay("2026-11-27");

        assertEquals("2026-11-27", DateUtils.dayOf(start));
        assertEquals("2026-11-27", DateUtils.dayOf(end));
        assertEquals("2026-11-28", DateUtils.dayOf(end + 1));
    }

    @Test
    public void pickerDatesAreReadInUtc() {
        assertEquals("2026-11-27",
                DateUtils.fromUtcDate(DateUtils.toUtcDate("2026-11-27")));
    }

    @Test
    public void invalidTimesAndDaysAreRejected() {
        assertTrue(DateUtils.isValidTime("23:59"));
        assertFalse(DateUtils.isValidTime("24:01"));
        assertFalse(DateUtils.isValidTime("9:00"));
        assertFalse(DateUtils.isValidDay("2026-02-30"));
    }
}
