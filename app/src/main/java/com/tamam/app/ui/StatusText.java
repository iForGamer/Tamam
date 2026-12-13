package com.tamam.app.ui;

import android.content.Context;

import com.tamam.app.R;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.util.DateUtils;

public final class StatusText {

    private StatusText() {
    }

    public static String title(Context context, CheckinManager.State state, Checkin checkin,
                               long reminderAt) {
        switch (state) {
            case STARTS_TOMORROW:
                return context.getString(R.string.home_status_starts_tomorrow,
                        DateUtils.displayTime(reminderAt));
            case BEFORE_REMINDER:
                return context.getString(R.string.home_status_before,
                        DateUtils.displayTime(reminderAt));
            case CHECKED_IN:
                return context.getString(checkin.isLate()
                                ? R.string.home_status_checked_in_late
                                : R.string.home_status_checked_in,
                        DateUtils.displayTime(checkin.getCheckedInAt()));
            case SENDING_ALERT:
                return context.getString(R.string.home_status_sending);
            case FAMILY_TOLD:
                return context.getString(R.string.home_status_told);
            case FAMILY_UNREACHABLE:
                return context.getString(R.string.home_status_unreachable);
            default:
                return context.getString(R.string.home_status_waiting);
        }
    }
}
