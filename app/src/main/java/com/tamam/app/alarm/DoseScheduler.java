package com.tamam.app.alarm;

import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class DoseScheduler {

    private static final int DAYS_IN_WEEK = 7;

    private DoseScheduler() {
    }

    public static long nextOccurrence(MedicineSchedule schedule, Medicine medicine, long now) {
        LocalDate today = LocalDate.parse(DateUtils.dayOf(now));
        LocalDate start = LocalDate.parse(medicine.getStartDate());
        LocalDate first = start.isAfter(today) ? start : today;
        LocalDate end = medicine.getEndDate() == null ? null
                : LocalDate.parse(medicine.getEndDate());
        for (int offset = 0; offset <= DAYS_IN_WEEK; offset++) {
            LocalDate date = first.plusDays(offset);
            if (end != null && date.isAfter(end)) {
                break;
            }
            if (isOnDay(schedule.getDaysMask(), date.getDayOfWeek())) {
                long time = DateUtils.millisAt(date.toString(), schedule.getTimeOfDay());
                if (time > now) {
                    return time;
                }
            }
        }
        return -1;
    }

    public static List<Long> occurrencesBetween(MedicineSchedule schedule, Medicine medicine,
                                                long after, long until) {
        List<Long> times = new ArrayList<>();
        long time = nextOccurrence(schedule, medicine, after);
        while (time != -1 && time <= until) {
            times.add(time);
            time = nextOccurrence(schedule, medicine, time);
        }
        return times;
    }

    public static boolean isOnDay(int daysMask, DayOfWeek day) {
        return (daysMask & dayBit(day)) != 0;
    }

    public static int dayBit(DayOfWeek day) {
        return 1 << (day.getValue() - 1);
    }
}
