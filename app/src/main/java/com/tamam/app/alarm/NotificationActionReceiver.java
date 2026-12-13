package com.tamam.app.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import com.tamam.app.R;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.LocaleHelper;

public class NotificationActionReceiver extends BroadcastReceiver {

    public static final String ACTION_CHECK_IN = "com.tamam.app.CHECK_IN";
    public static final String ACTION_TAKEN = "com.tamam.app.TAKEN";
    public static final String ACTION_SNOOZE = "com.tamam.app.SNOOZE";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        long doseId = intent.getLongExtra(AlarmReceiver.EXTRA_DOSE_ID, -1);
        Context appContext = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        AppExecutors.disk(() -> {
            try {
                if (ACTION_CHECK_IN.equals(action)) {
                    checkIn(appContext);
                } else if (ACTION_TAKEN.equals(action)) {
                    new DoseManager(appContext).take(doseId);
                } else if (ACTION_SNOOZE.equals(action)) {
                    new DoseManager(appContext).snooze(doseId);
                }
            } finally {
                pendingResult.finish();
            }
        });
    }

    private void checkIn(Context context) {
        CheckinManager.Result result = new CheckinManager(context).checkIn();
        int message = result == CheckinManager.Result.ALREADY_CHECKED_IN
                ? R.string.home_already_checked_in : R.string.home_check_in_saved;
        AppExecutors.main(() -> Toast.makeText(context,
                LocaleHelper.localized(context).getString(message), Toast.LENGTH_LONG).show());
    }
}
