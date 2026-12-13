package com.tamam.app.util;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {

    public static final String DEFAULT_CHECKIN_TIME = "09:00";
    public static final int DEFAULT_DEADLINE_MINUTES = 120;
    public static final int DEFAULT_BATTERY_THRESHOLD = 15;
    public static final int SENSITIVITY_LOW = 0;
    public static final int SENSITIVITY_MEDIUM = 1;
    public static final int SENSITIVITY_HIGH = 2;
    public static final int TEXT_NORMAL = 0;
    public static final int TEXT_LARGE = 1;
    public static final int TEXT_EXTRA_LARGE = 2;
    public static final String LANGUAGE_ENGLISH = "en";
    public static final String LANGUAGE_ARABIC = "ar";

    private static final String FILE = "tamam_prefs";

    private final SharedPreferences preferences;

    public Prefs(Context context) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public String getCheckinTime() {
        return preferences.getString("checkin_time", DEFAULT_CHECKIN_TIME);
    }

    public void setCheckinTime(String time) {
        putString("checkin_time", time);
    }

    public int getDeadlineMinutes() {
        return preferences.getInt("deadline_minutes", DEFAULT_DEADLINE_MINUTES);
    }

    public void setDeadlineMinutes(int minutes) {
        putInt("deadline_minutes", minutes);
    }

    public boolean isFallDetectionEnabled() {
        return preferences.getBoolean("fall_detection_enabled", false);
    }

    public void setFallDetectionEnabled(boolean enabled) {
        putBoolean("fall_detection_enabled", enabled);
    }

    public int getFallSensitivity() {
        return preferences.getInt("fall_sensitivity", SENSITIVITY_MEDIUM);
    }

    public void setFallSensitivity(int sensitivity) {
        putInt("fall_sensitivity", sensitivity);
    }

    public boolean isBatteryAlertEnabled() {
        return preferences.getBoolean("battery_alert_enabled", true);
    }

    public void setBatteryAlertEnabled(boolean enabled) {
        putBoolean("battery_alert_enabled", enabled);
    }

    public int getBatteryThreshold() {
        return preferences.getInt("battery_threshold", DEFAULT_BATTERY_THRESHOLD);
    }

    public void setBatteryThreshold(int percent) {
        putInt("battery_threshold", percent);
    }

    public int getTextScale() {
        return preferences.getInt("text_scale", TEXT_NORMAL);
    }

    public void setTextScale(int scale) {
        putInt("text_scale", scale);
    }

    public String getLanguage() {
        return preferences.getString("language", LANGUAGE_ENGLISH);
    }

    public void setLanguage(String language) {
        putString("language", language);
    }

    public String getPinHash() {
        return preferences.getString("pin_hash", null);
    }

    public String getPinSalt() {
        return preferences.getString("pin_salt", null);
    }

    public void setPin(String hash, String salt) {
        preferences.edit().putString("pin_hash", hash).putString("pin_salt", salt).apply();
    }

    public int getPinFailCount() {
        return preferences.getInt("pin_fail_count", 0);
    }

    public void setPinFailCount(int count) {
        putInt("pin_fail_count", count);
    }

    public long getPinLockedUntil() {
        return preferences.getLong("pin_locked_until", 0);
    }

    public void setPinLockedUntil(long time) {
        putLong("pin_locked_until", time);
    }

    public boolean isOnboardingDone() {
        return preferences.getBoolean("onboarding_done", false);
    }

    public void setOnboardingDone(boolean done) {
        putBoolean("onboarding_done", done);
    }

    public String getMonitoringStartDay() {
        return preferences.getString("monitoring_start_day", null);
    }

    public void setMonitoringStartDay(String day) {
        putString("monitoring_start_day", day);
    }

    public long getLastBackupAt() {
        return preferences.getLong("last_backup_at", 0);
    }

    public void setLastBackupAt(long time) {
        putLong("last_backup_at", time);
    }

    public long getLastAutoBackupAt() {
        return preferences.getLong("last_auto_backup_at", 0);
    }

    public void setLastAutoBackupAt(long time) {
        putLong("last_auto_backup_at", time);
    }

    public boolean isDemoMode() {
        return preferences.getBoolean("demo_mode", false);
    }

    public void setDemoMode(boolean enabled) {
        putBoolean("demo_mode", enabled);
    }

    public long getDemoReminderAt() {
        return preferences.getLong("demo_reminder_at", 0);
    }

    public void setDemoReminderAt(long time) {
        putLong("demo_reminder_at", time);
    }

    public boolean isBatteryAlertSent() {
        return preferences.getBoolean("battery_alert_sent", false);
    }

    public void setBatteryAlertSent(boolean sent) {
        putBoolean("battery_alert_sent", sent);
    }

    public long getLastDoseSyncAt() {
        return preferences.getLong("last_dose_sync_at", 0);
    }

    public void setLastDoseSyncAt(long time) {
        putLong("last_dose_sync_at", time);
    }

    public boolean isReadAloudEnabled() {
        return preferences.getBoolean("read_aloud_enabled", false);
    }

    public void setReadAloudEnabled(boolean enabled) {
        putBoolean("read_aloud_enabled", enabled);
    }

    public boolean isMissedDoseNoticeEnabled() {
        return preferences.getBoolean("missed_dose_notice_enabled", false);
    }

    public void setMissedDoseNoticeEnabled(boolean enabled) {
        putBoolean("missed_dose_notice_enabled", enabled);
    }

    public void clear() {
        preferences.edit().clear().apply();
    }

    private void putString(String key, String value) {
        preferences.edit().putString(key, value).apply();
    }

    private void putInt(String key, int value) {
        preferences.edit().putInt(key, value).apply();
    }

    private void putLong(String key, long value) {
        preferences.edit().putLong(key, value).apply();
    }

    private void putBoolean(String key, boolean value) {
        preferences.edit().putBoolean(key, value).apply();
    }
}
