package com.tamam.app.history;

import com.tamam.app.util.DateUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

public enum HistoryFilter {
    THIS_WEEK,
    LAST_SEVEN_DAYS,
    LAST_THIRTY_DAYS,
    CUSTOM;

    public static final int MAX_DAYS = 90;

    public DayRange range(String today, String customFrom, String customTo,
                          DayOfWeek firstDayOfWeek) {
        String from;
        String to = today;
        switch (this) {
            case THIS_WEEK:
                from = LocalDate.parse(today)
                        .with(TemporalAdjusters.previousOrSame(firstDayOfWeek)).toString();
                break;
            case LAST_SEVEN_DAYS:
                from = DateUtils.plusDays(today, -6);
                break;
            case LAST_THIRTY_DAYS:
                from = DateUtils.plusDays(today, -29);
                break;
            default:
                from = customFrom == null ? today : customFrom;
                to = customTo == null ? today : customTo;
                break;
        }
        String oldest = DateUtils.plusDays(today, 1 - MAX_DAYS);
        if (from.compareTo(oldest) < 0) {
            from = oldest;
        }
        if (to.compareTo(today) > 0) {
            to = today;
        }
        if (to.compareTo(from) < 0) {
            to = from;
        }
        return new DayRange(from, to);
    }
}
