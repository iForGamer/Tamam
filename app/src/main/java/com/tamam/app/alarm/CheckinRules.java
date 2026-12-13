package com.tamam.app.alarm;

import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public final class CheckinRules {

    public static final long DEMO_REMINDER_DELAY = 20_000L;
    public static final long DEMO_DEADLINE_DELAY = DateUtils.MINUTE;
    public static final int MAX_PAST_DAYS = 90;

    private CheckinRules() {
    }

    public static boolean isDemoDay(String day, boolean demoMode, long demoReminderAt) {
        return demoMode && demoReminderAt > 0 && DateUtils.dayOf(demoReminderAt).equals(day);
    }

    public static long deadlineAfter(long reminderAt, int deadlineMinutes, boolean demoDay) {
        return reminderAt + (demoDay ? DEMO_DEADLINE_DELAY
                : deadlineMinutes * DateUtils.MINUTE);
    }

    public static boolean isMonitored(String day, String startDay) {
        return startDay != null && day.compareTo(startDay) >= 0;
    }

    public static String firstMonitoredDay(String today, long now, long deadlineToday) {
        return deadlineToday <= now ? DateUtils.plusDays(today, 1) : today;
    }

    public static boolean shouldMarkMissed(CheckinStatus status, long now, long deadlineAt) {
        return status == CheckinStatus.PENDING && now >= deadlineAt;
    }

    public static List<String> pastDaysToReview(String startDay, String today) {
        List<String> days = new ArrayList<>();
        if (startDay == null) {
            return days;
        }
        String earliest = DateUtils.plusDays(today, -MAX_PAST_DAYS);
        String day = startDay.compareTo(earliest) > 0 ? startDay : earliest;
        while (day.compareTo(today) < 0) {
            days.add(day);
            day = DateUtils.plusDays(day, 1);
        }
        return days;
    }
}
