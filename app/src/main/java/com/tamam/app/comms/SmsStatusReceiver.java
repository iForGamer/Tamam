package com.tamam.app.comms;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.tamam.app.util.AppExecutors;

public class SmsStatusReceiver extends BroadcastReceiver {

    static final String EXTRA_ALERT_ID = "alert_id";
    static final String EXTRA_ATTEMPT = "attempt";
    static final String EXTRA_CONTACT_ID = "contact_id";

    private static final String TAG = "SmsStatusReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        boolean sent = getResultCode() == Activity.RESULT_OK;
        long alertId = intent.getLongExtra(EXTRA_ALERT_ID, -1);
        int attempt = intent.getIntExtra(EXTRA_ATTEMPT, 0);
        if (!sent) {
            Log.w(TAG, "Message to contact " + intent.getLongExtra(EXTRA_CONTACT_ID, -1)
                    + " was not sent");
        }
        Context appContext = context.getApplicationContext();
        PendingResult pendingResult = goAsync();
        AppExecutors.disk(() -> {
            try {
                SmsHelper.onSendResult(appContext, alertId, attempt, sent);
            } finally {
                pendingResult.finish();
            }
        });
    }
}
