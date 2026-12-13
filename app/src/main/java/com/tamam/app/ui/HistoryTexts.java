package com.tamam.app.ui;

import android.content.Context;
import android.content.res.Resources;

import androidx.annotation.StringRes;

import com.tamam.app.R;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.history.HistoryReport;
import com.tamam.app.util.DateUtils;

import java.util.Locale;

final class HistoryTexts {

    private final Context context;

    HistoryTexts(Context context) {
        this.context = context;
    }

    String range(HistoryReport report) {
        String from = day(report.getRange().getFrom());
        String to = day(report.getRange().getTo());
        return from.equals(to) ? from : context.getString(R.string.history_range, from, to);
    }

    String day(String day) {
        Locale locale = context.getResources().getConfiguration().getLocales().get(0);
        return DateUtils.displayDay(day, locale);
    }

    String checkins(HistoryReport report) {
        return context.getString(R.string.summary_checkins, report.getCheckedInDays(),
                context.getResources().getQuantityString(R.plurals.days_count,
                        report.getCheckinDays(), report.getCheckinDays()),
                late(report));
    }

    String medicines(HistoryReport report) {
        if (report.getAdherence().getTotal() == 0) {
            return context.getString(R.string.summary_no_doses);
        }
        int total = report.getAdherence().getTotal();
        return context.getString(R.string.summary_medicines, report.getAdherence().getPercent(),
                report.getAdherence().getTaken(), context.getResources()
                        .getQuantityString(R.plurals.doses_count, total, total));
    }

    String alerts(HistoryReport report) {
        return context.getString(R.string.summary_alerts, report.getAlertCount());
    }

    String summary(HistoryReport report, String seniorName) {
        Resources resources = context.getResources();
        String medicines = report.getAdherence().getTotal() == 0
                ? context.getString(R.string.share_no_medicines)
                : context.getString(R.string.share_medicines,
                report.getAdherence().getPercent(), report.getAdherence().getTaken(),
                report.getAdherence().getTotal());
        return context.getString(R.string.share_summary, seniorName, range(report),
                report.getCheckedInDays(),
                resources.getQuantityString(R.plurals.days_count, report.getCheckinDays(),
                        report.getCheckinDays()),
                late(report), medicines,
                resources.getQuantityString(R.plurals.alerts_count, report.getAlertCount(),
                        report.getAlertCount()));
    }

    @StringRes
    static int doseStatus(DoseStatus status) {
        switch (status) {
            case TAKEN:
                return R.string.dose_status_taken;
            case SNOOZED:
                return R.string.dose_status_snoozed;
            case MISSED:
                return R.string.dose_status_missed;
            case SKIPPED:
                return R.string.dose_status_skipped;
            default:
                return R.string.dose_status_pending;
        }
    }

    @StringRes
    static int alertType(AlertType type) {
        switch (type) {
            case MISSED_CHECKIN:
                return R.string.alert_type_missed_checkin;
            case EMERGENCY:
                return R.string.alert_type_emergency;
            case FALL:
                return R.string.alert_type_fall;
            case LOW_BATTERY:
                return R.string.alert_type_low_battery;
            case CHECKIN_UPDATE:
                return R.string.alert_type_checkin_update;
            case MISSED_DOSE:
                return R.string.alert_type_missed_dose;
            default:
                return R.string.alert_type_test;
        }
    }

    @StringRes
    static int alertOutcome(AlertOutcome outcome) {
        switch (outcome) {
            case SENT:
                return R.string.alert_outcome_sent;
            case FAILED:
                return R.string.alert_outcome_failed;
            case CANCELLED:
                return R.string.alert_outcome_cancelled;
            default:
                return R.string.alert_outcome_pending;
        }
    }

    private String late(HistoryReport report) {
        return context.getResources().getQuantityString(R.plurals.late_count,
                report.getLateDays(), report.getLateDays());
    }
}
