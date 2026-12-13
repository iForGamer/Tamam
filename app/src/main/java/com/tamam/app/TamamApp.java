package com.tamam.app;

import android.app.Application;
import android.os.StrictMode;

import com.tamam.app.alarm.NotificationHelper;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.HistoryPurger;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;

public class TamamApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            enableStrictMode();
        }
        new NotificationHelper(this).createChannels();
        AppExecutors.disk(() -> {
            HistoryPurger.purge(DbHelper.get(this), DateUtils.today());
            ReminderManager.rescheduleAll(this);
        });
    }

    private void enableStrictMode() {
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder()
                .detectAll()
                .penaltyLog()
                .build());
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .penaltyLog()
                .build());
    }
}
