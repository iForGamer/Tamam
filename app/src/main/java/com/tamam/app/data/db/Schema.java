package com.tamam.app.data.db;

public final class Schema {

    public static final String SENIOR_PROFILE = "senior_profile";
    public static final String CONTACTS = "contacts";
    public static final String MEDICINES = "medicines";
    public static final String SCHEDULES = "medicine_schedules";
    public static final String DOSE_LOGS = "dose_logs";
    public static final String CHECKINS = "checkins";
    public static final String ALERTS = "alerts";

    public static final String[] CREATE_STATEMENTS = {
            "CREATE TABLE senior_profile ("
                    + "_id INTEGER PRIMARY KEY CHECK (_id = 1), "
                    + "full_name TEXT NOT NULL, "
                    + "phone TEXT, "
                    + "emergency_notes TEXT)",

            "CREATE TABLE contacts ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "phone TEXT NOT NULL, "
                    + "relationship TEXT, "
                    + "is_primary INTEGER NOT NULL DEFAULT 0 CHECK (is_primary IN (0,1)), "
                    + "priority INTEGER NOT NULL DEFAULT 1, "
                    + "receives_alerts INTEGER NOT NULL DEFAULT 1 CHECK (receives_alerts IN (0,1)), "
                    + "created_at INTEGER NOT NULL)",

            "CREATE UNIQUE INDEX idx_contacts_phone ON contacts(phone)",

            "CREATE TABLE medicines ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "name TEXT NOT NULL, "
                    + "dosage TEXT, "
                    + "notes TEXT, "
                    + "start_date TEXT NOT NULL, "
                    + "end_date TEXT, "
                    + "is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)), "
                    + "created_at INTEGER NOT NULL)",

            "CREATE TABLE medicine_schedules ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "medicine_id INTEGER NOT NULL REFERENCES medicines(_id) ON DELETE CASCADE, "
                    + "time_of_day TEXT NOT NULL, "
                    + "days_mask INTEGER NOT NULL DEFAULT 127)",

            "CREATE INDEX idx_sched_med ON medicine_schedules(medicine_id)",

            "CREATE TABLE dose_logs ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "medicine_id INTEGER NOT NULL REFERENCES medicines(_id) ON DELETE RESTRICT, "
                    + "schedule_id INTEGER REFERENCES medicine_schedules(_id) ON DELETE SET NULL, "
                    + "scheduled_at INTEGER NOT NULL, "
                    + "status TEXT NOT NULL DEFAULT 'PENDING' "
                    + "CHECK (status IN ('PENDING','TAKEN','SNOOZED','MISSED','SKIPPED')), "
                    + "acted_at INTEGER, "
                    + "snooze_count INTEGER NOT NULL DEFAULT 0, "
                    + "UNIQUE (medicine_id, scheduled_at))",

            "CREATE INDEX idx_dose_time ON dose_logs(scheduled_at)",

            "CREATE TABLE checkins ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "day TEXT NOT NULL UNIQUE, "
                    + "status TEXT NOT NULL DEFAULT 'PENDING' "
                    + "CHECK (status IN ('PENDING','CHECKED_IN','MISSED')), "
                    + "checked_in_at INTEGER, "
                    + "alert_sent_at INTEGER, "
                    + "deadline_at INTEGER NOT NULL)",

            "CREATE TABLE alerts ("
                    + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + "type TEXT NOT NULL CHECK (type IN ('MISSED_CHECKIN','EMERGENCY','FALL',"
                    + "'LOW_BATTERY','CHECKIN_UPDATE','TEST','MISSED_DOSE')), "
                    + "day TEXT NOT NULL, "
                    + "created_at INTEGER NOT NULL, "
                    + "latitude REAL, "
                    + "longitude REAL, "
                    + "message TEXT NOT NULL, "
                    + "recipients INTEGER NOT NULL DEFAULT 0, "
                    + "failed_count INTEGER NOT NULL DEFAULT 0, "
                    + "outcome TEXT NOT NULL DEFAULT 'PENDING' "
                    + "CHECK (outcome IN ('PENDING','SENT','FAILED','CANCELLED')))",

            "CREATE INDEX idx_alerts_day_type ON alerts(day, type)",

            "CREATE UNIQUE INDEX idx_one_missed_alert_per_day ON alerts(day) "
                    + "WHERE type = 'MISSED_CHECKIN'"
    };

    private Schema() {
    }
}
