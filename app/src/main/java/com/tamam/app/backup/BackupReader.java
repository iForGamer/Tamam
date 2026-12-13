package com.tamam.app.backup;

import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;
import com.tamam.app.util.Validators;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BackupReader {

    private BackupReader() {
    }

    public static BackupData read(String text) throws BackupException {
        if (text == null || text.trim().isEmpty()) {
            throw new BackupException(BackupException.Problem.EMPTY);
        }
        JSONObject root;
        try {
            root = new JSONObject(text);
        } catch (JSONException e) {
            throw new BackupException(BackupException.Problem.UNREADABLE);
        }
        if (!BackupWriter.APP_NAME.equals(root.optString("app"))) {
            throw new BackupException(BackupException.Problem.NOT_TAMAM);
        }
        int version = root.optInt("format_version", 0);
        if (version > BackupWriter.FORMAT_VERSION) {
            throw new BackupException(BackupException.Problem.NEWER_VERSION);
        }
        require(version == BackupWriter.FORMAT_VERSION);
        try {
            BackupData data = new BackupData();
            data.createdAt = root.getLong("created_at");
            data.senior = root.isNull("senior") ? null : senior(root.getJSONObject("senior"));
            data.contacts = contacts(root.getJSONArray("contacts"));
            data.medicines = medicines(root.getJSONArray("medicines"));
            data.doses = doses(root.getJSONArray("dose_logs"), data.medicines);
            data.checkins = checkins(root.getJSONArray("checkins"));
            data.alerts = alerts(root.getJSONArray("alerts"));
            data.settings = settings(root.getJSONObject("settings"));
            return data;
        } catch (JSONException | IllegalArgumentException e) {
            throw new BackupException(BackupException.Problem.INVALID_DATA);
        }
    }

    private static SeniorProfile senior(JSONObject json) throws JSONException, BackupException {
        String name = json.getString("full_name");
        require(Validators.isValidName(name));
        return new SeniorProfile(name, optional(json, "phone"),
                optional(json, "emergency_notes"));
    }

    private static List<Contact> contacts(JSONArray array)
            throws JSONException, BackupException {
        List<Contact> contacts = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        Set<String> phones = new HashSet<>();
        int primaries = 0;
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.getJSONObject(i);
            Contact contact = new Contact();
            contact.setId(json.getLong("_id"));
            contact.setName(json.getString("name"));
            contact.setPhone(json.getString("phone"));
            contact.setRelationship(optional(json, "relationship"));
            contact.setPrimary(json.getBoolean("is_primary"));
            contact.setPriority(json.getInt("priority"));
            contact.setReceivesAlerts(json.getBoolean("receives_alerts"));
            contact.setCreatedAt(json.getLong("created_at"));
            require(Validators.isValidName(contact.getName()));
            require(Validators.isValidPhone(contact.getPhone()));
            require(ids.add(contact.getId()) && phones.add(contact.getPhone()));
            primaries += contact.isPrimary() ? 1 : 0;
            contacts.add(contact);
        }
        require(contacts.isEmpty() || primaries == 1);
        return contacts;
    }

    private static List<Medicine> medicines(JSONArray array)
            throws JSONException, BackupException {
        List<Medicine> medicines = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        Set<Long> scheduleIds = new HashSet<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.getJSONObject(i);
            Medicine medicine = new Medicine();
            medicine.setId(json.getLong("_id"));
            medicine.setName(json.getString("name"));
            medicine.setDosage(optional(json, "dosage"));
            medicine.setNotes(optional(json, "notes"));
            medicine.setStartDate(json.getString("start_date"));
            medicine.setEndDate(optional(json, "end_date"));
            medicine.setActive(json.getBoolean("is_active"));
            medicine.setCreatedAt(json.getLong("created_at"));
            require(ids.add(medicine.getId()));
            require(Validators.isValidName(medicine.getName()));
            require(Validators.isValidDateRange(medicine.getStartDate(), medicine.getEndDate()));
            JSONArray schedules = json.getJSONArray("schedules");
            for (int j = 0; j < schedules.length(); j++) {
                JSONObject item = schedules.getJSONObject(j);
                MedicineSchedule schedule = new MedicineSchedule(item.getString("time_of_day"),
                        item.getInt("days_mask"));
                schedule.setId(item.getLong("_id"));
                schedule.setMedicineId(medicine.getId());
                require(scheduleIds.add(schedule.getId()));
                require(DateUtils.isValidTime(schedule.getTimeOfDay()));
                require(schedule.getDaysMask() > 0
                        && schedule.getDaysMask() <= MedicineSchedule.EVERY_DAY);
                medicine.getSchedules().add(schedule);
            }
            medicines.add(medicine);
        }
        return medicines;
    }

    private static List<DoseLog> doses(JSONArray array, List<Medicine> medicines)
            throws JSONException, BackupException {
        Set<Long> medicineIds = new HashSet<>();
        Set<Long> scheduleIds = new HashSet<>();
        for (Medicine medicine : medicines) {
            medicineIds.add(medicine.getId());
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                scheduleIds.add(schedule.getId());
            }
        }
        List<DoseLog> doses = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        Set<String> times = new HashSet<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.getJSONObject(i);
            DoseLog dose = new DoseLog();
            dose.setId(json.getLong("_id"));
            dose.setMedicineId(json.getLong("medicine_id"));
            dose.setScheduleId(json.optLong("schedule_id"));
            dose.setScheduledAt(json.getLong("scheduled_at"));
            dose.setStatus(DoseStatus.valueOf(json.getString("status")));
            dose.setActedAt(json.optLong("acted_at"));
            dose.setSnoozeCount(json.getInt("snooze_count"));
            require(ids.add(dose.getId()));
            require(medicineIds.contains(dose.getMedicineId()));
            require(dose.getScheduleId() == 0 || scheduleIds.contains(dose.getScheduleId()));
            require(times.add(dose.getMedicineId() + ":" + dose.getScheduledAt()));
            require(dose.getSnoozeCount() >= 0
                    && dose.getSnoozeCount() <= DoseLogDao.MAX_SNOOZES);
            doses.add(dose);
        }
        return doses;
    }

    private static List<Checkin> checkins(JSONArray array)
            throws JSONException, BackupException {
        List<Checkin> checkins = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        Set<String> days = new HashSet<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.getJSONObject(i);
            Checkin checkin = new Checkin();
            checkin.setId(json.getLong("_id"));
            checkin.setDay(json.getString("day"));
            checkin.setStatus(CheckinStatus.valueOf(json.getString("status")));
            checkin.setCheckedInAt(json.optLong("checked_in_at"));
            checkin.setAlertSentAt(json.optLong("alert_sent_at"));
            checkin.setDeadlineAt(json.getLong("deadline_at"));
            require(DateUtils.isValidDay(checkin.getDay()));
            require(ids.add(checkin.getId()) && days.add(checkin.getDay()));
            checkins.add(checkin);
        }
        return checkins;
    }

    private static List<AlertLog> alerts(JSONArray array)
            throws JSONException, BackupException {
        List<AlertLog> alerts = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        Set<String> missedDays = new HashSet<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.getJSONObject(i);
            AlertLog alert = new AlertLog();
            alert.setId(json.getLong("_id"));
            alert.setType(AlertType.valueOf(json.getString("type")));
            alert.setDay(json.getString("day"));
            alert.setCreatedAt(json.getLong("created_at"));
            alert.setLatitude(json.isNull("latitude") ? null : json.getDouble("latitude"));
            alert.setLongitude(json.isNull("longitude") ? null : json.getDouble("longitude"));
            alert.setMessage(json.getString("message"));
            alert.setRecipients(json.getInt("recipients"));
            alert.setFailedCount(json.getInt("failed_count"));
            alert.setOutcome(AlertOutcome.valueOf(json.getString("outcome")));
            require(DateUtils.isValidDay(alert.getDay()));
            require(ids.add(alert.getId()));
            require(alert.getType() != AlertType.MISSED_CHECKIN
                    || missedDays.add(alert.getDay()));
            alerts.add(alert);
        }
        return alerts;
    }

    private static BackupSettings settings(JSONObject json)
            throws JSONException, BackupException {
        BackupSettings settings = new BackupSettings();
        settings.checkinTime = json.getString("checkin_time");
        settings.deadlineMinutes = json.getInt("deadline_minutes");
        settings.fallDetectionEnabled = json.getBoolean("fall_detection_enabled");
        settings.fallSensitivity = json.getInt("fall_sensitivity");
        settings.batteryAlertEnabled = json.getBoolean("battery_alert_enabled");
        settings.batteryThreshold = json.getInt("battery_threshold");
        settings.textScale = json.getInt("text_scale");
        settings.language = json.getString("language");
        settings.readAloudEnabled = json.optBoolean("read_aloud_enabled");
        settings.missedDoseNoticeEnabled = json.optBoolean("missed_dose_notice_enabled");
        require(Validators.isDeadlineWithinDay(settings.checkinTime, settings.deadlineMinutes));
        require(inRange(settings.fallSensitivity, Prefs.SENSITIVITY_LOW,
                Prefs.SENSITIVITY_HIGH));
        require(inRange(settings.batteryThreshold, 1, 100));
        require(inRange(settings.textScale, Prefs.TEXT_NORMAL, Prefs.TEXT_EXTRA_LARGE));
        require(Prefs.LANGUAGE_ENGLISH.equals(settings.language)
                || Prefs.LANGUAGE_ARABIC.equals(settings.language));
        return settings;
    }

    private static String optional(JSONObject json, String key) throws JSONException {
        return json.isNull(key) ? null : json.getString(key);
    }

    private static boolean inRange(int value, int min, int max) {
        return value >= min && value <= max;
    }

    private static void require(boolean condition) throws BackupException {
        if (!condition) {
            throw new BackupException(BackupException.Problem.INVALID_DATA);
        }
    }
}
