package com.tamam.app.comms;

import android.content.Context;
import android.location.Location;

import com.tamam.app.R;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.LocaleHelper;

import java.util.Locale;

public class AlertMessages {

    private final Context context;
    private final String name;

    public AlertMessages(Context context) {
        this.context = LocaleHelper.localized(context);
        SeniorProfile profile = new SeniorProfileDao(DbHelper.get(context)).get();
        name = profile == null ? this.context.getString(R.string.sms_unknown_name)
                : profile.getFullName();
    }

    public static String mapLink(double latitude, double longitude) {
        return String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f",
                latitude, longitude);
    }

    public String missedCheckin(String day, long deadlineAt) {
        if (day.equals(DateUtils.today())) {
            return context.getString(R.string.sms_missed_checkin, name,
                    DateUtils.displayTime(deadlineAt));
        }
        return context.getString(R.string.sms_missed_checkin_past, name, day,
                DateUtils.displayTime(deadlineAt));
    }

    public String checkinUpdate() {
        return context.getString(R.string.sms_checkin_update, name);
    }

    public String emergency(long time, Location location) {
        return context.getString(R.string.sms_emergency, name, DateUtils.displayTime(time),
                locationText(location));
    }

    public String fall(long time, Location location) {
        return context.getString(R.string.sms_fall, name, DateUtils.displayTime(time),
                locationText(location));
    }

    public String fallCancelled() {
        return context.getString(R.string.alert_fall_cancelled, name);
    }

    public String lowBattery(int percent) {
        return context.getString(R.string.sms_low_battery, name, percent);
    }

    public String missedDose(String medicine, long scheduledAt) {
        return context.getString(R.string.sms_missed_dose, name, medicine,
                DateUtils.displayTime(scheduledAt));
    }

    public String test() {
        return context.getString(R.string.sms_test, name);
    }

    private String locationText(Location location) {
        if (location == null) {
            return context.getString(R.string.sms_location_unavailable);
        }
        return context.getString(R.string.sms_location,
                mapLink(location.getLatitude(), location.getLongitude()));
    }
}
