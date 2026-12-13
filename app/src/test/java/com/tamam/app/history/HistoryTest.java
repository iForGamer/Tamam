package com.tamam.app.history;

import static org.junit.Assert.assertEquals;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.util.DateUtils;

import org.junit.Test;

import java.time.DayOfWeek;
import java.util.Arrays;

public class HistoryTest {

    private static final String TODAY = "2026-11-27";

    @Test
    public void thisWeekStartsOnTheFirstDayOfTheWeek() {
        DayRange range = HistoryFilter.THIS_WEEK.range(TODAY, null, null, DayOfWeek.SUNDAY);

        assertEquals("2026-11-22", range.getFrom());
        assertEquals(TODAY, range.getTo());
    }

    @Test
    public void lastSevenDaysIncludeToday() {
        DayRange range =
                HistoryFilter.LAST_SEVEN_DAYS.range(TODAY, null, null, DayOfWeek.SUNDAY);

        assertEquals("2026-11-21", range.getFrom());
    }

    @Test
    public void customRangeIsLimitedToNinetyDaysAndToday() {
        DayRange range = HistoryFilter.CUSTOM.range(TODAY, "2025-01-01", "2027-01-01",
                DayOfWeek.SUNDAY);

        assertEquals("2026-08-30", range.getFrom());
        assertEquals(TODAY, range.getTo());
    }

    @Test
    public void summaryMatchesAHandCount() {
        DoseLog taken = dose("2026-11-26", DoseStatus.TAKEN);
        DoseLog missed = dose("2026-11-26", DoseStatus.MISSED);
        DoseLog open = dose(TODAY, DoseStatus.PENDING);
        AlertLog fall = new AlertLog(AlertType.FALL, "2026-11-25", 1, "m", 0);
        fall.setOutcome(AlertOutcome.CANCELLED);

        HistoryReport report = HistoryBuilder.build(new DayRange("2026-11-24", TODAY),
                Arrays.asList(
                        checkin("2026-11-24", CheckinStatus.CHECKED_IN, -1),
                        checkin("2026-11-25", CheckinStatus.CHECKED_IN, 1),
                        checkin("2026-11-26", CheckinStatus.MISSED, 0),
                        checkin(TODAY, CheckinStatus.PENDING, 0)),
                Arrays.asList(taken, missed, open),
                Arrays.asList(
                        new AlertLog(AlertType.MISSED_CHECKIN, "2026-11-26", 1, "m", 1),
                        new AlertLog(AlertType.TEST, "2026-11-26", 1, "m", 1),
                        fall));

        assertEquals(2, report.getCheckedInDays());
        assertEquals(3, report.getCheckinDays());
        assertEquals(1, report.getLateDays());
        assertEquals(1, report.getAdherence().getTaken());
        assertEquals(2, report.getAdherence().getTotal());
        assertEquals(1, report.getAlertCount());
        assertEquals(TODAY, report.getDays().get(0).getDay());
        assertEquals(4, report.getDays().size());
    }

    @Test
    public void emptyPeriodDoesNotDivideByZero() {
        HistoryReport report = HistoryBuilder.build(new DayRange(TODAY, TODAY),
                Arrays.asList(), Arrays.asList(), Arrays.asList());

        assertEquals(0, report.getAdherence().getPercent());
        assertEquals(0, report.getDays().size());
    }

    private Checkin checkin(String day, CheckinStatus status, long minutesAfterDeadline) {
        Checkin checkin = new Checkin();
        checkin.setDay(day);
        checkin.setStatus(status);
        checkin.setDeadlineAt(DateUtils.millisAt(day, "11:00"));
        checkin.setCheckedInAt(checkin.getDeadlineAt()
                + minutesAfterDeadline * DateUtils.MINUTE);
        return checkin;
    }

    private DoseLog dose(String day, DoseStatus status) {
        DoseLog dose = new DoseLog();
        dose.setScheduledAt(DateUtils.millisAt(day, "08:00"));
        dose.setStatus(status);
        return dose;
    }
}
