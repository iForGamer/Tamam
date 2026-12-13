package com.tamam.app.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import androidx.core.content.ContextCompat;

import com.tamam.app.ui.widget.CheckinWidget;

public final class AppEvents {

    private static final String ACTION_DATA_CHANGED = "com.tamam.app.DATA_CHANGED";

    private AppEvents() {
    }

    public static void notifyChanged(Context context) {
        context.sendBroadcast(new Intent(ACTION_DATA_CHANGED)
                .setPackage(context.getPackageName()));
        CheckinWidget.refresh(context);
    }

    public static void register(Context context, BroadcastReceiver receiver) {
        ContextCompat.registerReceiver(context, receiver, new IntentFilter(ACTION_DATA_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED);
    }
}
