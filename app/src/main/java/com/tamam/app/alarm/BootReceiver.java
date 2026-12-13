package com.tamam.app.alarm;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.tamam.app.service.FallDetectionService;
import com.tamam.app.util.AppExecutors;

import java.util.Arrays;
import java.util.List;

@SuppressLint("InlinedApi")
public class BootReceiver extends BroadcastReceiver {

    private static final List<String> ACTIONS = Arrays.asList(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED);

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (!ACTIONS.contains(action)) {
            return;
        }
        Context appContext = context.getApplicationContext();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            FallDetectionService.startIfEnabled(appContext);
        }
        PendingResult pendingResult = goAsync();
        AppExecutors.disk(() -> {
            try {
                ReminderManager.rescheduleAll(appContext);
            } finally {
                pendingResult.finish();
            }
        });
    }
}
