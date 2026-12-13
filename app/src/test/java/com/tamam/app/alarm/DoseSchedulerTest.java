package com.tamam.app.alarm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;

import org.junit.Test;

import java.time.DayOfWeek;
import java.util.List;

public class DoseSchedulerTest {

    private static final String FRIDAY = "2026-11-27";

    private final Medicine medicine = new Medicine("Metformin", null, "2026-11-01");
    private final MedicineSchedule daily =
            new MedicineSchedule("14:00", MedicineSchedule.EVERY_DAY);

    @Test
    public void laterTodayIsReturnedForToday() {
        assertEquals(at(FRIDAY, "14:00"),
                DoseScheduler.nextOccurrence(daily, medicine, at(FRIDAY, "09:00")));
    }

    @Test
    public void timeAlreadyPassedMovesToTomorrow() {
        assertEquals(at("2026-11-28", "14:00"),
                DoseScheduler.nextOccurrence(daily, medicine, at(FRIDAY, "14:00")));
    }

    @Test
    public void onlySelectedDaysAreUsed() {
        MedicineSchedule mondays =
                new MedicineSchedule("08:00", DoseScheduler.dayBit(DayOfWeek.MONDAY));

        assertEquals(at("2026-11-30", "08:00"),
                DoseScheduler.nextOccurrence(mondays, medicine, at(FRIDAY, "09:00")));
    }

    @Test
    public void theSameWeekdayCanBeNextWeek() {
        MedicineSchedule fridays =
                new MedicineSchedule("08:00", DoseScheduler.dayBit(DayOfWeek.FRIDAY));

        assertEquals(at("2026-12-04", "08:00"),
                DoseScheduler.nextOccurrence(fridays, medicine, at(FRIDAY, "09:00")));
    }

    @Test
    public void nothingAfterTheEndDate() {
        medicine.setEndDate(FRIDAY);

        assertEquals(-1,
                DoseScheduler.nextOccurrence(daily, medicine, at(FRIDAY, "15:00")));
    }

    @Test
    public void futureStartDateIsRespected() {
        medicine.setStartDate("2026-12-10");

        assertEquals(at("2026-12-10", "14:00"),
                DoseScheduler.nextOccurrence(daily, medicine, at(FRIDAY, "09:00")));
    }

    @Test
    public void occurrencesBetweenTwoMomentsAreListed() {
        List<Long> times = DoseScheduler.occurrencesBetween(daily, medicine,
                at("2026-11-25", "15:00"), at(FRIDAY, "14:00"));

        assertEquals(2, times.size());
        assertEquals(at("2026-11-26", "14:00"), (long) times.get(0));
    }

    @Test
    public void mondayIsTheFirstBit() {
        assertTrue(DoseScheduler.isOnDay(1, DayOfWeek.MONDAY));
        assertFalse(DoseScheduler.isOnDay(1, DayOfWeek.SUNDAY));
        assertTrue(DoseScheduler.isOnDay(64, DayOfWeek.SUNDAY));
    }

    private long at(String day, String time) {
        return DateUtils.millisAt(day, time);
    }
}
