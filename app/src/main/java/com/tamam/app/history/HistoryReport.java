package com.tamam.app.history;

import com.tamam.app.data.model.Adherence;

import java.util.List;

public class HistoryReport {

    private final DayRange range;
    private final List<HistoryDay> days;
    private final int checkedInDays;
    private final int checkinDays;
    private final int lateDays;
    private final Adherence adherence;
    private final int alertCount;

    HistoryReport(DayRange range, List<HistoryDay> days, int checkedInDays, int checkinDays,
                  int lateDays, Adherence adherence, int alertCount) {
        this.range = range;
        this.days = days;
        this.checkedInDays = checkedInDays;
        this.checkinDays = checkinDays;
        this.lateDays = lateDays;
        this.adherence = adherence;
        this.alertCount = alertCount;
    }

    public DayRange getRange() {
        return range;
    }

    public List<HistoryDay> getDays() {
        return days;
    }

    public int getCheckedInDays() {
        return checkedInDays;
    }

    public int getCheckinDays() {
        return checkinDays;
    }

    public int getLateDays() {
        return lateDays;
    }

    public Adherence getAdherence() {
        return adherence;
    }

    public int getAlertCount() {
        return alertCount;
    }
}
