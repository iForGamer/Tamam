package com.tamam.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.R;
import com.tamam.app.alarm.BatteryMonitor;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.alarm.DoseManager;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DemoData;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.Speaker;
import com.tamam.app.util.LocaleHelper;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

public class SettingsViewModel extends AndroidViewModel {

    private static final int DEMO_TAPS = 5;

    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private int versionTaps;

    public SettingsViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<Integer> getMessage() {
        return message;
    }

    void messageShown() {
        message.setValue(null);
    }

    void countVersionTap() {
        versionTaps++;
        if (versionTaps < DEMO_TAPS) {
            return;
        }
        versionTaps = 0;
        boolean enable = !new Prefs(getApplication()).isDemoMode();
        AppExecutors.disk(() -> {
            new CheckinManager(getApplication()).setDemoMode(enable);
            message.postValue(enable ? R.string.settings_demo_on : R.string.settings_demo_off);
        });
    }

    void restartToday() {
        AppExecutors.disk(() -> {
            new CheckinManager(getApplication()).restartToday();
            message.postValue(R.string.settings_demo_restarted);
        });
    }

    // Same spoken reminder as the real alarms (only when "Read reminders aloud" is on).
    private void speak(String text) {
        AppExecutors.main(() -> Speaker.speak(getApplication(), text, () -> { }));
    }

    void simulateMissedCheckin() {
        AppExecutors.disk(() -> {
            new CheckinManager(getApplication()).simulateMissedCheckin();
            message.postValue(R.string.demo_done_missed_checkin);
        });
    }

    void showCheckinReminder() {
        AppExecutors.disk(() -> {
            new CheckinManager(getApplication()).showReminderNow();
            message.postValue(R.string.demo_done_checkin_reminder);
            speak(LocaleHelper.localized(getApplication())
                    .getString(R.string.notification_checkin_text));
        });
    }

    void simulateDose() {
        AppExecutors.disk(() -> {
            DoseLog dose = new DoseManager(getApplication()).simulateDose();
            message.postValue(dose != null ? R.string.demo_done_dose : R.string.demo_no_medicine);
            if (dose != null) {
                speak(LocaleHelper.localized(getApplication()).getString(
                        R.string.notification_dose_title, dose.getMedicineName()));
            }
        });
    }

    void simulateMissedDose() {
        AppExecutors.disk(() -> {
            boolean done = new DoseManager(getApplication()).simulateMissedDose();
            message.postValue(done ? R.string.demo_done_missed_dose : R.string.demo_no_medicine);
        });
    }

    void simulateLowBattery() {
        AppExecutors.disk(() -> {
            new BatteryMonitor(getApplication()).simulateLowBattery();
            message.postValue(R.string.demo_done_low_battery);
        });
    }

    void loadDemoData() {
        AppExecutors.disk(() -> {
            Application application = getApplication();
            new DemoData(application, DbHelper.get(application)).load(DateUtils.today());
            new Prefs(application).setLastDoseSyncAt(System.currentTimeMillis());
            ReminderManager.rescheduleAll(application);
            AppEvents.notifyChanged(application);
            message.postValue(R.string.settings_demo_loaded);
        });
    }
}
