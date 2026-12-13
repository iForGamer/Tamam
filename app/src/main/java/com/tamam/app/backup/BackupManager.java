package com.tamam.app.backup;

import android.content.Context;
import android.net.Uri;

import androidx.core.content.FileProvider;

import com.tamam.app.alarm.CheckinRules;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.service.FallDetectionService;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class BackupManager {

    public static final String MIME_TYPE = "application/json";
    public static final int AUTOMATIC_COPIES = 4;

    private static final String FOLDER = "backups";
    private static final String MANUAL_PREFIX = "tamam-backup-";
    private static final String AUTOMATIC_PREFIX = "tamam-auto-";
    private static final String SAFETY_PREFIX = "tamam-before-restore-";
    private static final int MAX_BYTES = 10 * 1024 * 1024;

    private final Context context;
    private final DbHelper helper;
    private final Prefs prefs;

    public BackupManager(Context context) {
        this(context, DbHelper.get(context));
    }

    public BackupManager(Context context, DbHelper helper) {
        this.context = context.getApplicationContext();
        this.helper = helper;
        prefs = new Prefs(this.context);
    }

    public static String suggestedFileName() {
        return fileName(MANUAL_PREFIX);
    }

    public BackupData collect() {
        BackupData data = new BackupData();
        data.createdAt = System.currentTimeMillis();
        helper.runInTransaction(() -> {
            data.senior = new SeniorProfileDao(helper).get();
            data.contacts = new ContactDao(helper).getAll();
            data.medicines = new MedicineDao(helper).getAll();
            data.doses = new DoseLogDao(helper).getAll();
            data.checkins = new CheckinDao(helper).getAll();
            data.alerts = new AlertDao(helper).getAll();
        });
        data.settings = currentSettings();
        return data;
    }

    public void saveTo(Uri target) throws IOException {
        try (OutputStream output = context.getContentResolver().openOutputStream(target, "wt")) {
            if (output == null) {
                throw new IOException("The file could not be opened");
            }
            write(output);
        }
        prefs.setLastBackupAt(System.currentTimeMillis());
    }

    public Uri createShareFile() throws IOException {
        File folder = new File(context.getCacheDir(), FOLDER);
        File file = writeFile(folder, suggestedFileName());
        prefs.setLastBackupAt(System.currentTimeMillis());
        return FileProvider.getUriForFile(context,
                context.getPackageName() + ".files", file);
    }

    public void createAutomaticBackup() throws IOException {
        if (!prefs.isOnboardingDone()) {
            return;
        }
        File folder = backupFolder();
        writeFile(folder, fileName(AUTOMATIC_PREFIX));
        removeOldCopies(folder);
        prefs.setLastAutoBackupAt(System.currentTimeMillis());
    }

    public BackupData read(Uri source) throws BackupException {
        try (InputStream input = context.getContentResolver().openInputStream(source)) {
            if (input == null) {
                throw new BackupException(BackupException.Problem.UNREADABLE);
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count = input.read(buffer);
            while (count != -1) {
                bytes.write(buffer, 0, count);
                if (bytes.size() > MAX_BYTES) {
                    throw new BackupException(BackupException.Problem.UNREADABLE);
                }
                count = input.read(buffer);
            }
            return BackupReader.read(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException | SecurityException e) {
            throw new BackupException(BackupException.Problem.UNREADABLE);
        }
    }

    public void restore(BackupData data) throws IOException {
        writeFile(backupFolder(), fileName(SAFETY_PREFIX));
        ReminderManager.cancelAll(context);
        replaceData(data);
        applySettings(data);
        ReminderManager.rescheduleAll(context);
        FallDetectionService.startIfEnabled(context);
        AppEvents.notifyChanged(context);
    }

    public void replaceData(BackupData data) {
        helper.runInTransaction(() -> {
            SeniorProfileDao profiles = new SeniorProfileDao(helper);
            ContactDao contacts = new ContactDao(helper);
            MedicineDao medicines = new MedicineDao(helper);
            DoseLogDao doses = new DoseLogDao(helper);
            CheckinDao checkins = new CheckinDao(helper);
            AlertDao alerts = new AlertDao(helper);
            alerts.deleteAll();
            checkins.deleteAll();
            doses.deleteAll();
            medicines.deleteAll();
            contacts.deleteAll();
            profiles.deleteAll();
            if (data.senior != null) {
                profiles.save(data.senior);
            }
            for (Contact contact : data.contacts) {
                contacts.insertRaw(contact);
            }
            for (Medicine medicine : data.medicines) {
                medicines.insertRaw(medicine);
            }
            for (DoseLog dose : data.doses) {
                doses.insertRaw(dose);
            }
            for (Checkin checkin : data.checkins) {
                checkins.insertRaw(checkin);
            }
            for (AlertLog alert : data.alerts) {
                alerts.insertRaw(alert);
            }
        });
    }

    private BackupSettings currentSettings() {
        BackupSettings settings = new BackupSettings();
        settings.checkinTime = prefs.getCheckinTime();
        settings.deadlineMinutes = prefs.getDeadlineMinutes();
        settings.fallDetectionEnabled = prefs.isFallDetectionEnabled();
        settings.fallSensitivity = prefs.getFallSensitivity();
        settings.batteryAlertEnabled = prefs.isBatteryAlertEnabled();
        settings.batteryThreshold = prefs.getBatteryThreshold();
        settings.textScale = prefs.getTextScale();
        settings.language = prefs.getLanguage();
        settings.readAloudEnabled = prefs.isReadAloudEnabled();
        settings.missedDoseNoticeEnabled = prefs.isMissedDoseNoticeEnabled();
        return settings;
    }

    private void applySettings(BackupData data) {
        BackupSettings settings = data.settings;
        prefs.setCheckinTime(settings.checkinTime);
        prefs.setDeadlineMinutes(settings.deadlineMinutes);
        prefs.setFallDetectionEnabled(settings.fallDetectionEnabled);
        prefs.setFallSensitivity(settings.fallSensitivity);
        prefs.setBatteryAlertEnabled(settings.batteryAlertEnabled);
        prefs.setBatteryThreshold(settings.batteryThreshold);
        prefs.setTextScale(settings.textScale);
        prefs.setLanguage(settings.language);
        prefs.setReadAloudEnabled(settings.readAloudEnabled);
        prefs.setMissedDoseNoticeEnabled(settings.missedDoseNoticeEnabled);
        prefs.setDemoMode(false);
        prefs.setDemoReminderAt(0);
        prefs.setBatteryAlertSent(false);
        long now = System.currentTimeMillis();
        String today = DateUtils.today();
        long deadline = DateUtils.millisAt(today, settings.checkinTime)
                + settings.deadlineMinutes * DateUtils.MINUTE;
        prefs.setMonitoringStartDay(CheckinRules.firstMonitoredDay(today, now, deadline));
        prefs.setLastDoseSyncAt(now);
        prefs.setOnboardingDone(data.senior != null && !data.contacts.isEmpty());
    }

    private File backupFolder() {
        File external = context.getExternalFilesDir(FOLDER);
        return external != null ? external : new File(context.getFilesDir(), FOLDER);
    }

    private File writeFile(File folder, String name) throws IOException {
        if (!folder.isDirectory() && !folder.mkdirs()) {
            throw new IOException("The backup folder could not be created");
        }
        File file = new File(folder, name);
        try (OutputStream output = new FileOutputStream(file)) {
            write(output);
        }
        return file;
    }

    private void write(OutputStream output) throws IOException {
        output.write(BackupWriter.write(collect()).getBytes(StandardCharsets.UTF_8));
    }

    private void removeOldCopies(File folder) throws IOException {
        File[] copies = folder.listFiles((directory, name) -> name.startsWith(AUTOMATIC_PREFIX));
        if (copies == null) {
            return;
        }
        Arrays.sort(copies);
        for (int i = 0; i < copies.length - AUTOMATIC_COPIES; i++) {
            if (!copies[i].delete()) {
                throw new IOException("An old backup could not be removed");
            }
        }
    }

    private static String fileName(String prefix) {
        return prefix + DateUtils.fileStamp(System.currentTimeMillis()) + ".json";
    }
}
