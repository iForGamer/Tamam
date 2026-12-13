package com.tamam.app.util;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

import com.tamam.app.R;

public final class IntentHelper {

    private IntentHelper() {
    }

    public static boolean safeStart(Context context, Intent intent) {
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        if (intent.resolveActivity(context.getPackageManager()) == null) {
            showNoApp(context);
            return false;
        }
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            showNoApp(context);
            return false;
        }
    }

    public static void openSettings(Context context, Intent intent) {
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            showNoApp(context);
        }
    }

    public static void openAppSettings(Context context) {
        openSettings(context, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.getPackageName(), null)));
    }

    private static void showNoApp(Context context) {
        Toast.makeText(context, R.string.error_no_app_for_action, Toast.LENGTH_LONG).show();
    }
}
