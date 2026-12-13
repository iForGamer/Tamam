package com.tamam.app.alarm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.util.DateUtils;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class CheckinRulesTest {

    private static final String TODAY = "2026-11-27";

    private final long deadline = DateUtils.millisAt(TODAY, "11:00");

    @Test
    public void pendingDayIsMissedOnlyAfterTheDeadline() {
        assertFalse(CheckinRules.shouldMarkMissed(CheckinStatus.PENDING, deadline - 1,
                deadline));
        assertTrue(CheckinRules.shouldMarkMissed(CheckinStatus.PENDING, deadline, deadline));
    }

    @Test
    public void checkedInOrMissedDaysAreNotMarkedAgain() {
        assertFalse(CheckinRules.shouldMarkMissed(CheckinStatus.CHECKED_IN, deadline + 1,
                deadline));
        assertFalse(CheckinRules.shouldMarkMissed(CheckinStatus.MISSED, deadline + 1,
                deadline));
    }

    @Test
    public void setupAfterTheDeadlineStartsTomorrow() {
        assertEquals("2026-11-28",
                CheckinRules.firstMonitoredDay(TODAY, deadline + 1, deadline));
        assertEquals(TODAY, CheckinRules.firstMonitoredDay(TODAY, deadline - 1, deadline));
    }

    @Test
    public void daysBeforeTheStartAreNotMonitored() {
        assertFalse(CheckinRules.isMonitored(TODAY, "2026-11-28"));
        assertTrue(CheckinRules.isMonitored(TODAY, TODAY));
        assertFalse(CheckinRules.isMonitored(TODAY, null));
    }

    @Test
    public void pastDaysAreReviewedFromTheStartDay() {
        assertEquals(Arrays.asList("2026-11-25", "2026-11-26"),
                CheckinRules.pastDaysToReview("2026-11-25", TODAY));
        assertEquals(Collections.emptyList(),
                CheckinRules.pastDaysToReview("2026-11-28", TODAY));
        assertEquals(CheckinRules.MAX_PAST_DAYS,
                CheckinRules.pastDaysToReview("2025-01-01", TODAY).size());
    }

    @Test
    public void demoModeUsesAOneMinuteDeadline() {
        assertEquals(deadline + 60_000, CheckinRules.deadlineAfter(deadline, 120, true));
        assertEquals(deadline + 120 * 60_000L,
                CheckinRules.deadlineAfter(deadline, 120, false));
        assertTrue(CheckinRules.isDemoDay(TODAY, true, deadline));
        assertFalse(CheckinRules.isDemoDay("2026-11-28", true, deadline));
        assertFalse(CheckinRules.isDemoDay(TODAY, false, deadline));
    }

    @Test
    public void checkInAfterTheDeadlineIsLate() {
        Checkin checkin = new Checkin();
        checkin.setStatus(CheckinStatus.CHECKED_IN);
        checkin.setDeadlineAt(deadline);
        checkin.setCheckedInAt(deadline - 1);
        assertFalse(checkin.isLate());

        checkin.setCheckedInAt(deadline + 1);

        assertTrue(checkin.isLate());
    }

    @Test
    public void batteryAlertIsSentOnceUntilRecharged() {
        assertTrue(BatteryRules.shouldAlert(15, false, 15, false));
        assertFalse(BatteryRules.shouldAlert(14, false, 15, true));
        assertFalse(BatteryRules.shouldAlert(10, true, 15, false));
        assertFalse(BatteryRules.shouldAlert(16, false, 15, false));
        assertTrue(BatteryRules.shouldRearm(16, false, 15));
        assertTrue(BatteryRules.shouldRearm(10, true, 15));
        assertFalse(BatteryRules.shouldRearm(10, false, 15));
    }
}
