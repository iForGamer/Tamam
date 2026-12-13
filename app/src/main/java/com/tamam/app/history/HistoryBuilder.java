package com.tamam.app.history;

import com.tamam.app.data.model.Adherence;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class HistoryBuilder {

    private HistoryBuilder() {
    }

    public static HistoryReport build(DayRange range, List<Checkin> checkins,
                                      List<DoseLog> doses, List<AlertLog> alerts) {
        Map<String, HistoryDay> days = new TreeMap<>(Collections.reverseOrder());
        int checkedIn = 0;
        int counted = 0;
        int late = 0;
        for (Checkin checkin : checkins) {
            day(days, checkin.getDay()).setCheckin(checkin);
            if (checkin.getStatus() != CheckinStatus.PENDING) {
                counted++;
            }
            if (checkin.getStatus() == CheckinStatus.CHECKED_IN) {
                checkedIn++;
            }
            if (checkin.isLate()) {
                late++;
            }
        }
        int taken = 0;
        int missed = 0;
        for (DoseLog dose : doses) {
            day(days, DateUtils.dayOf(dose.getScheduledAt())).getDoses().add(dose);
            if (dose.getStatus() == DoseStatus.TAKEN) {
                taken++;
            } else if (dose.getStatus() == DoseStatus.MISSED) {
                missed++;
            }
        }
        int alertCount = 0;
        for (AlertLog alert : alerts) {
            day(days, alert.getDay()).getAlerts().add(alert);
            if (countsAsAlert(alert)) {
                alertCount++;
            }
        }
        return new HistoryReport(range, new ArrayList<>(days.values()), checkedIn, counted,
                late, new Adherence(taken, missed), alertCount);
    }

    private static boolean countsAsAlert(AlertLog alert) {
        AlertType type = alert.getType();
        return (type == AlertType.MISSED_CHECKIN || type == AlertType.EMERGENCY
                || type == AlertType.FALL) && alert.getOutcome() != AlertOutcome.CANCELLED;
    }

    private static HistoryDay day(Map<String, HistoryDay> days, String key) {
        HistoryDay day = days.get(key);
        if (day == null) {
            day = new HistoryDay(key);
            days.put(key, day);
        }
        return day;
    }
}
