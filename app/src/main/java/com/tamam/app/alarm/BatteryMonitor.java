package com.tamam.app.alarm;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;

import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.util.Prefs;

public class BatteryMonitor {

    private final Context context;
    private final Prefs prefs;

    public BatteryMonitor(Context context) {
        this.context = context.getApplicationContext();
        prefs = new Prefs(this.context);
    }

    /** Presentation helper: sends the low-battery alert now, whatever the real battery level. */
    public void simulateLowBattery() {
        int percent = Math.max(1, prefs.getBatteryThreshold() - 1);
        SmsHelper.sendAlert(context, AlertType.LOW_BATTERY,
                new AlertMessages(context).lowBattery(percent),
                new ContactDao(DbHelper.get(context)).getAlertRecipients(), null);
    }

    public void check() {
        if (!prefs.isOnboardingDone() || !prefs.isBatteryAlertEnabled()) {
            return;
        }
        Intent battery = context.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (battery == null) {
            return;
        }
        int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
        if (level < 0 || scale <= 0) {
            return;
        }
        int percent = level * 100 / scale;
        boolean charging = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
        int threshold = prefs.getBatteryThreshold();
        if (BatteryRules.shouldRearm(percent, charging, threshold)) {
            prefs.setBatteryAlertSent(false);
        } else if (BatteryRules.shouldAlert(percent, charging, threshold,
                prefs.isBatteryAlertSent())) {
            SmsHelper.sendAlert(context, AlertType.LOW_BATTERY,
                    new AlertMessages(context).lowBattery(percent),
                    new ContactDao(DbHelper.get(context)).getAlertRecipients(), null);
            prefs.setBatteryAlertSent(true);
        }
    }
}
