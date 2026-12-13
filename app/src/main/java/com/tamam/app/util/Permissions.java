package com.tamam.app.util;

import android.Manifest;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.PowerManager;

import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

public final class Permissions {

    private Permissions() {
    }

    public static boolean isGranted(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean canShowNotifications(Context context) {
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    public static boolean canSendSms(Context context) {
        return isGranted(context, Manifest.permission.SEND_SMS);
    }

    public static boolean hasLocation(Context context) {
        return isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
                || isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    public static boolean hasBackgroundLocation(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ? hasLocation(context)
                : isGranted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION);
    }

    public static boolean canScheduleExactAlarms(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || context.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    public static boolean canUseFullScreen(Context context) {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                || context.getSystemService(NotificationManager.class).canUseFullScreenIntent();
    }

    public static boolean ignoresBatteryOptimizations(Context context) {
        return context.getSystemService(PowerManager.class)
                .isIgnoringBatteryOptimizations(context.getPackageName());
    }
}
