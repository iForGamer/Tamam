package com.tamam.app.backup;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.data.model.SeniorProfile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class BackupWriter {

    public static final String APP_NAME = "Tamam";
    public static final int FORMAT_VERSION = 1;
    public static final int SCHEMA_VERSION = 1;

    private BackupWriter() {
    }

    public static String write(BackupData data) {
        try {
            JSONObject root = new JSONObject();
            root.put("app", APP_NAME);
            root.put("format_version", FORMAT_VERSION);
            root.put("schema_version", SCHEMA_VERSION);
            root.put("created_at", data.createdAt);
            root.put("senior", data.senior == null ? JSONObject.NULL : senior(data.senior));
            JSONArray contacts = new JSONArray();
            for (Contact contact : data.contacts) {
                contacts.put(contact(contact));
            }
            root.put("contacts", contacts);
            JSONArray medicines = new JSONArray();
            for (Medicine medicine : data.medicines) {
                medicines.put(medicine(medicine));
            }
            root.put("medicines", medicines);
            JSONArray doses = new JSONArray();
            for (DoseLog dose : data.doses) {
                doses.put(dose(dose));
            }
            root.put("dose_logs", doses);
            JSONArray checkins = new JSONArray();
            for (Checkin checkin : data.checkins) {
                checkins.put(checkin(checkin));
            }
            root.put("checkins", checkins);
            JSONArray alerts = new JSONArray();
            for (AlertLog alert : data.alerts) {
                alerts.put(alert(alert));
            }
            root.put("alerts", alerts);
            root.put("settings", settings(data.settings));
            return root.toString(2);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JSONObject senior(SeniorProfile profile) throws JSONException {
        return new JSONObject()
                .put("full_name", profile.getFullName())
                .put("phone", profile.getPhone())
                .put("emergency_notes", profile.getEmergencyNotes());
    }

    private static JSONObject contact(Contact contact) throws JSONException {
        return new JSONObject()
                .put("_id", contact.getId())
                .put("name", contact.getName())
                .put("phone", contact.getPhone())
                .put("relationship", contact.getRelationship())
                .put("is_primary", contact.isPrimary())
                .put("priority", contact.getPriority())
                .put("receives_alerts", contact.isReceivesAlerts())
                .put("created_at", contact.getCreatedAt());
    }

    private static JSONObject medicine(Medicine medicine) throws JSONException {
        JSONArray schedules = new JSONArray();
        for (MedicineSchedule schedule : medicine.getSchedules()) {
            schedules.put(new JSONObject()
                    .put("_id", schedule.getId())
                    .put("time_of_day", schedule.getTimeOfDay())
                    .put("days_mask", schedule.getDaysMask()));
        }
        return new JSONObject()
                .put("_id", medicine.getId())
                .put("name", medicine.getName())
                .put("dosage", medicine.getDosage())
                .put("notes", medicine.getNotes())
                .put("start_date", medicine.getStartDate())
                .put("end_date", medicine.getEndDate())
                .put("is_active", medicine.isActive())
                .put("created_at", medicine.getCreatedAt())
                .put("schedules", schedules);
    }

    private static JSONObject dose(DoseLog dose) throws JSONException {
        return new JSONObject()
                .put("_id", dose.getId())
                .put("medicine_id", dose.getMedicineId())
                .put("schedule_id", dose.getScheduleId())
                .put("scheduled_at", dose.getScheduledAt())
                .put("status", dose.getStatus().name())
                .put("acted_at", dose.getActedAt())
                .put("snooze_count", dose.getSnoozeCount());
    }

    private static JSONObject checkin(Checkin checkin) throws JSONException {
        return new JSONObject()
                .put("_id", checkin.getId())
                .put("day", checkin.getDay())
                .put("status", checkin.getStatus().name())
                .put("checked_in_at", checkin.getCheckedInAt())
                .put("alert_sent_at", checkin.getAlertSentAt())
                .put("deadline_at", checkin.getDeadlineAt());
    }

    private static JSONObject alert(AlertLog alert) throws JSONException {
        return new JSONObject()
                .put("_id", alert.getId())
                .put("type", alert.getType().name())
                .put("day", alert.getDay())
                .put("created_at", alert.getCreatedAt())
                .put("latitude", alert.getLatitude())
                .put("longitude", alert.getLongitude())
                .put("message", alert.getMessage())
                .put("recipients", alert.getRecipients())
                .put("failed_count", alert.getFailedCount())
                .put("outcome", alert.getOutcome().name());
    }

    private static JSONObject settings(BackupSettings settings) throws JSONException {
        return new JSONObject()
                .put("checkin_time", settings.checkinTime)
                .put("deadline_minutes", settings.deadlineMinutes)
                .put("fall_detection_enabled", settings.fallDetectionEnabled)
                .put("fall_sensitivity", settings.fallSensitivity)
                .put("battery_alert_enabled", settings.batteryAlertEnabled)
                .put("battery_threshold", settings.batteryThreshold)
                .put("text_scale", settings.textScale)
                .put("language", settings.language)
                .put("read_aloud_enabled", settings.readAloudEnabled)
                .put("missed_dose_notice_enabled", settings.missedDoseNoticeEnabled);
    }
}
