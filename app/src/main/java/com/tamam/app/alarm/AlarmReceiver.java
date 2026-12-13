package com.tamam.app.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tamam.app.R;
import com.tamam.app.backup.BackupManager;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.LocaleHelper;
import com.tamam.app.util.Speaker;

import java.io.IOException;

public class AlarmReceiver extends BroadcastReceiver {

    public static final String ACTION_CHECKIN_REMINDER = "com.tamam.app.CHECKIN_REMINDER";
    public static final String ACTION_CHECKIN_DEADLINE = "com.tamam.app.CHECKIN_DEADLINE";
    public static final String ACTION_DOSE_DUE = "com.tamam.app.DOSE_DUE";
    public static final String ACTION_DOSE_TIMEOUT = "com.tamam.app.DOSE_TIMEOUT";
    public static final String ACTION_SNOOZE_END = "com.tamam.app.SNOOZE_END";
    public static final String ACTION_BATTERY_CHECK = "com.tamam.app.BATTERY_CHECK";
    public static final String ACTION_AUTO_BACKUP = "com.tamam.app.AUTO_BACKUP";
    public static final String ACTION_SMS_RETRY = "com.tamam.app.SMS_RETRY";

    public static final String EXTRA_SCHEDULE_ID = "schedule_id";
    public static final String EXTRA_SCHEDULED_AT = "scheduled_at";
    public static final String EXTRA_DOSE_ID = "dose_id";
    public static final String EXTRA_ALERT_ID = "alert_id";
    public static final String EXTRA_ATTEMPT = "attempt";

    private static final String TAG = "AlarmReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (action == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        AppExecutors.disk(() -> {
            String spoken = null;
            try {
                spoken = handle(appContext, action, intent);
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Alarm " + action + " failed", e);
            }
            if (spoken == null) {
                pendingResult.finish();
            } else {
                String text = spoken;
                AppExecutors.main(() ->
                        Speaker.speak(appContext, text, pendingResult::finish));
            }
        });
    }

    private String handle(Context context, String action, Intent intent) throws IOException {
        switch (action) {
            case ACTION_CHECKIN_REMINDER:
                CheckinManager checkins = new CheckinManager(context);
                checkins.showReminder();
                ReminderManager.scheduleCheckinAlarms(context);
                return checkins.currentState() == CheckinManager.State.WAITING
                        ? LocaleHelper.localized(context)
                        .getString(R.string.notification_checkin_text) : null;
            case ACTION_CHECKIN_DEADLINE:
                new CheckinManager(context).evaluateToday();
                ReminderManager.scheduleCheckinAlarms(context);
                return null;
            case ACTION_DOSE_DUE:
                DoseLog dose = new DoseManager(context).onDoseDue(
                        intent.getLongExtra(EXTRA_SCHEDULE_ID, -1),
                        intent.getLongExtra(EXTRA_SCHEDULED_AT, 0));
                return dose != null && dose.getStatus().isOpen()
                        ? LocaleHelper.localized(context).getString(
                        R.string.notification_dose_title, dose.getMedicineName()) : null;
            case ACTION_DOSE_TIMEOUT:
                new DoseManager(context).onTimeout(intent.getLongExtra(EXTRA_DOSE_ID, -1));
                return null;
            case ACTION_SNOOZE_END:
                new DoseManager(context).onSnoozeEnd(intent.getLongExtra(EXTRA_DOSE_ID, -1));
                return null;
            case ACTION_BATTERY_CHECK:
                new BatteryMonitor(context).check();
                ReminderManager.scheduleBatteryCheck(context);
                return null;
            case ACTION_AUTO_BACKUP:
                new BackupManager(context).createAutomaticBackup();
                ReminderManager.scheduleAutoBackup(context);
                return null;
            case ACTION_SMS_RETRY:
                SmsHelper.retry(context, intent.getLongExtra(EXTRA_ALERT_ID, -1),
                        intent.getIntExtra(EXTRA_ATTEMPT, SmsHelper.MAX_RETRIES));
                return null;
            default:
                return null;
        }
    }
}
