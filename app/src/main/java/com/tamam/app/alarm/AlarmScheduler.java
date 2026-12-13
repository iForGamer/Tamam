package com.tamam.app.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.tamam.app.util.Permissions;

public final class AlarmScheduler {

    private AlarmScheduler() {
    }

    public static void scheduleExact(Context context, long triggerAt, String action,
                                     int requestCode, Bundle extras) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        Intent intent = alarmIntent(context, action);
        if (extras != null) {
            intent.putExtras(extras);
        }
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        if (Permissions.canScheduleExactAlarms(context)) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt,
                    pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt,
                    pendingIntent);
        }
    }

    public static void cancel(Context context, String action, int requestCode) {
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, requestCode,
                alarmIntent(context, action),
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent != null) {
            context.getSystemService(AlarmManager.class).cancel(pendingIntent);
            pendingIntent.cancel();
        }
    }

    private static Intent alarmIntent(Context context, String action) {
        return new Intent(context, AlarmReceiver.class).setAction(action);
    }
}
