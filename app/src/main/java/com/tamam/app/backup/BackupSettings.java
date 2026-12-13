package com.tamam.app.backup;

import com.tamam.app.util.Prefs;

public class BackupSettings {

    String checkinTime = Prefs.DEFAULT_CHECKIN_TIME;
    int deadlineMinutes = Prefs.DEFAULT_DEADLINE_MINUTES;
    boolean fallDetectionEnabled;
    int fallSensitivity = Prefs.SENSITIVITY_MEDIUM;
    boolean batteryAlertEnabled = true;
    int batteryThreshold = Prefs.DEFAULT_BATTERY_THRESHOLD;
    int textScale = Prefs.TEXT_NORMAL;
    String language = Prefs.LANGUAGE_ENGLISH;
    boolean readAloudEnabled;
    boolean missedDoseNoticeEnabled;
}
