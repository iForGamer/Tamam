package com.tamam.app.history;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.DoseLog;

import java.util.ArrayList;
import java.util.List;

public class HistoryDay {

    private final String day;
    private Checkin checkin;
    private final List<DoseLog> doses = new ArrayList<>();
    private final List<AlertLog> alerts = new ArrayList<>();

    HistoryDay(String day) {
        this.day = day;
    }

    public String getDay() {
        return day;
    }

    public Checkin getCheckin() {
        return checkin;
    }

    void setCheckin(Checkin checkin) {
        this.checkin = checkin;
    }

    public List<DoseLog> getDoses() {
        return doses;
    }

    public List<AlertLog> getAlerts() {
        return alerts;
    }
}
