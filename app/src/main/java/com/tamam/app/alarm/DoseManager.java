package com.tamam.app.alarm;

import android.content.Context;

import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

import java.util.Collections;

public class DoseManager {

    public static final long WINDOW = 60 * DateUtils.MINUTE;
    public static final long SNOOZE = 10 * DateUtils.MINUTE;

    private static final int MAX_SYNC_DAYS = 90;

    private final Context context;
    private final Prefs prefs;
    private final DbHelper helper;
    private final DoseLogDao doses;
    private final MedicineDao medicines;
    private final NotificationHelper notifications;

    public DoseManager(Context context) {
        this.context = context.getApplicationContext();
        prefs = new Prefs(this.context);
        helper = DbHelper.get(this.context);
        doses = new DoseLogDao(helper);
        medicines = new MedicineDao(helper);
        notifications = new NotificationHelper(this.context);
    }

    public DoseLog onDoseDue(long scheduleId, long scheduledAt) {
        MedicineSchedule schedule = medicines.getScheduleById(scheduleId);
        Medicine medicine = schedule == null ? null
                : medicines.getById(schedule.getMedicineId());
        if (medicine == null || !medicine.isActive()) {
            return null;
        }
        long id = doses.createIfMissing(medicine.getId(), scheduleId, scheduledAt);
        DoseLog dose = doses.getById(id);
        present(dose);
        ReminderManager.scheduleNextDose(context, scheduleId);
        AppEvents.notifyChanged(context);
        return doses.getById(id);
    }

    public void take(long doseId) {
        if (doses.markTaken(doseId, System.currentTimeMillis())) {
            ReminderManager.cancelDoseAlarms(context, doseId);
            notifications.cancelDose(doseId);
            AppEvents.notifyChanged(context);
        }
    }

    public void snooze(long doseId) {
        long now = System.currentTimeMillis();
        if (doses.markSnoozed(doseId, now)) {
            notifications.cancelDose(doseId);
            ReminderManager.scheduleSnoozeEnd(context, doseId, now + SNOOZE);
            AppEvents.notifyChanged(context);
        }
    }

    public void onSnoozeEnd(long doseId) {
        DoseLog dose = doses.getById(doseId);
        if (dose == null || !dose.getStatus().isOpen()) {
            return;
        }
        if (System.currentTimeMillis() >= dose.getScheduledAt() + WINDOW) {
            onTimeout(doseId);
        } else {
            notifications.showDose(dose);
        }
    }

    public void onTimeout(long doseId) {
        if (!doses.markMissed(doseId)) {
            return;
        }
        ReminderManager.cancelDoseAlarms(context, doseId);
        DoseLog dose = doses.getById(doseId);
        notifications.showDoseMissed(dose);
        sendMissedNotice(dose);
        AppEvents.notifyChanged(context);
    }

    /**
     * Presentation helper: makes the first active medicine due right now and shows its
     * reminder notification. Returns the dose, or null when there is no active medicine.
     */
    public DoseLog simulateDose() {
        DoseLog dose = createDoseNow();
        if (dose == null) {
            return null;
        }
        present(dose);
        AppEvents.notifyChanged(context);
        return dose;
    }

    /**
     * Presentation helper: makes the first active medicine due and treats it as missed at
     * once. Returns false when there is no active medicine.
     */
    public boolean simulateMissedDose() {
        DoseLog dose = createDoseNow();
        if (dose == null) {
            return false;
        }
        onTimeout(dose.getId());
        return true;
    }

    private DoseLog createDoseNow() {
        long now = System.currentTimeMillis();
        for (Medicine medicine : medicines.getActive()) {
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                DoseLog dose = doses.getById(
                        doses.createIfMissing(medicine.getId(), schedule.getId(), now));
                if (dose != null) {
                    return dose;
                }
            }
        }
        return null;
    }

    public void saveMedicine(Medicine medicine) {
        syncDueDoses();
        if (medicine.getId() > 0) {
            ReminderManager.cancelMedicineAlarms(context, medicines.getById(medicine.getId()));
            medicines.update(medicine);
        } else {
            medicines.insertWithSchedules(medicine);
        }
        ReminderManager.rescheduleAll(context);
        AppEvents.notifyChanged(context);
    }

    public void deleteMedicine(long medicineId) {
        syncDueDoses();
        ReminderManager.cancelMedicineAlarms(context, medicines.getById(medicineId));
        for (DoseLog dose : doses.getOpen()) {
            if (dose.getMedicineId() == medicineId) {
                doses.markSkipped(dose.getId());
                ReminderManager.cancelDoseAlarms(context, dose.getId());
                notifications.cancelDose(dose.getId());
            }
        }
        medicines.softDelete(medicineId);
        ReminderManager.rescheduleAll(context);
        AppEvents.notifyChanged(context);
    }

    public void syncDueDoses() {
        if (!prefs.isOnboardingDone()) {
            return;
        }
        long now = System.currentTimeMillis();
        long last = prefs.getLastDoseSyncAt();
        if (last > 0) {
            long from = Math.max(last, now - MAX_SYNC_DAYS * DateUtils.DAY_MILLIS);
            helper.runInTransaction(() -> createDosesBetween(from, now));
        }
        prefs.setLastDoseSyncAt(now);
    }

    public void restoreOpenDoses() {
        for (DoseLog missed : doses.markMissedOlderThan(System.currentTimeMillis() - WINDOW)) {
            ReminderManager.cancelDoseAlarms(context, missed.getId());
            notifications.showDoseMissed(missed);
        }
        for (DoseLog dose : doses.getOpen()) {
            present(dose);
        }
    }

    private void createDosesBetween(long from, long now) {
        for (Medicine medicine : medicines.getActive()) {
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                for (long time : DoseScheduler.occurrencesBetween(schedule, medicine, from,
                        now)) {
                    if (time + WINDOW <= now) {
                        doses.insertMissedIfAbsent(medicine.getId(), schedule.getId(), time);
                    } else {
                        doses.createIfMissing(medicine.getId(), schedule.getId(), time);
                    }
                }
            }
        }
    }

    private void present(DoseLog dose) {
        if (!dose.getStatus().isOpen()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now >= dose.getScheduledAt() + WINDOW) {
            onTimeout(dose.getId());
            return;
        }
        ReminderManager.scheduleDoseTimeout(context, dose.getId(),
                dose.getScheduledAt() + WINDOW);
        if (dose.getStatus() == DoseStatus.SNOOZED && dose.getActedAt() + SNOOZE > now) {
            ReminderManager.scheduleSnoozeEnd(context, dose.getId(), dose.getActedAt() + SNOOZE);
        } else {
            notifications.showDose(dose);
        }
    }

    private void sendMissedNotice(DoseLog dose) {
        Contact primary = new ContactDao(helper).getPrimary();
        if (prefs.isMissedDoseNoticeEnabled() && primary != null) {
            String message = new AlertMessages(context)
                    .missedDose(dose.getMedicineName(), dose.getScheduledAt());
            SmsHelper.sendAlert(context, AlertType.MISSED_DOSE, message,
                    Collections.singletonList(primary), null);
        }
    }
}
