package com.tamam.app.alarm;

import android.content.Context;
import android.os.Bundle;

import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

public final class ReminderManager {

    public static final long BATTERY_INTERVAL = 30 * DateUtils.MINUTE;
    public static final long BACKUP_INTERVAL = 7 * DateUtils.DAY_MILLIS;

    private static final int REQUEST_CHECKIN_REMINDER = 1;
    private static final int REQUEST_CHECKIN_DEADLINE = 2;
    private static final int REQUEST_BATTERY_CHECK = 3;
    private static final int REQUEST_AUTO_BACKUP = 4;
    private static final int REQUEST_SMS_RETRY = 5;
    private static final int REQUEST_DOSE_DUE = 1_000;
    private static final int REQUEST_DOSE_TIMEOUT = 100_000;
    private static final int REQUEST_SNOOZE_END = 200_000;

    private ReminderManager() {
    }

    public static void rescheduleAll(Context context) {
        if (!new Prefs(context).isOnboardingDone()) {
            cancelAll(context);
            return;
        }
        CheckinManager checkins = new CheckinManager(context);
        checkins.refreshTodayDeadline();
        checkins.evaluateToday();
        scheduleCheckinAlarms(context);
        DoseManager doses = new DoseManager(context);
        doses.syncDueDoses();
        doses.restoreOpenDoses();
        for (Medicine medicine : new MedicineDao(DbHelper.get(context)).getAll()) {
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                scheduleNextDose(context, schedule.getId());
            }
        }
        scheduleBatteryCheck(context);
        scheduleAutoBackup(context);
    }

    public static void cancelAll(Context context) {
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_CHECKIN_REMINDER,
                REQUEST_CHECKIN_REMINDER);
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_CHECKIN_DEADLINE,
                REQUEST_CHECKIN_DEADLINE);
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_BATTERY_CHECK,
                REQUEST_BATTERY_CHECK);
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_AUTO_BACKUP, REQUEST_AUTO_BACKUP);
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_SMS_RETRY, REQUEST_SMS_RETRY);
        DbHelper helper = DbHelper.get(context);
        for (Medicine medicine : new MedicineDao(helper).getAll()) {
            cancelMedicineAlarms(context, medicine);
        }
        for (DoseLog dose : new DoseLogDao(helper).getOpen()) {
            cancelDoseAlarms(context, dose.getId());
        }
    }

    public static void scheduleCheckinAlarms(Context context) {
        CheckinManager checkins = new CheckinManager(context);
        long now = System.currentTimeMillis();
        String today = DateUtils.today();
        String tomorrow = DateUtils.plusDays(today, 1);

        long reminderAt = checkins.reminderTimeFor(today);
        if (reminderAt <= now) {
            reminderAt = checkins.reminderTimeFor(tomorrow);
        }
        AlarmScheduler.scheduleExact(context, reminderAt,
                AlarmReceiver.ACTION_CHECKIN_REMINDER, REQUEST_CHECKIN_REMINDER, null);

        Checkin checkin = new CheckinDao(DbHelper.get(context)).get(today);
        long todayDeadline = checkin == null ? checkins.deadlineFor(today)
                : checkin.getDeadlineAt();
        boolean todayStillOpen = (checkin == null || checkin.getStatus() == CheckinStatus.PENDING)
                && todayDeadline > now && checkins.isMonitored(today);
        AlarmScheduler.scheduleExact(context,
                todayStillOpen ? todayDeadline : checkins.deadlineFor(tomorrow),
                AlarmReceiver.ACTION_CHECKIN_DEADLINE, REQUEST_CHECKIN_DEADLINE, null);
    }

    public static void scheduleNextDose(Context context, long scheduleId) {
        MedicineDao medicines = new MedicineDao(DbHelper.get(context));
        MedicineSchedule schedule = medicines.getScheduleById(scheduleId);
        Medicine medicine = schedule == null ? null
                : medicines.getById(schedule.getMedicineId());
        long next = medicine == null || !medicine.isActive() ? -1
                : DoseScheduler.nextOccurrence(schedule, medicine, System.currentTimeMillis());
        if (next == -1) {
            cancelScheduleAlarm(context, scheduleId);
            return;
        }
        Bundle extras = new Bundle();
        extras.putLong(AlarmReceiver.EXTRA_SCHEDULE_ID, scheduleId);
        extras.putLong(AlarmReceiver.EXTRA_SCHEDULED_AT, next);
        AlarmScheduler.scheduleExact(context, next, AlarmReceiver.ACTION_DOSE_DUE,
                REQUEST_DOSE_DUE + (int) scheduleId, extras);
    }

    public static void cancelMedicineAlarms(Context context, Medicine medicine) {
        for (MedicineSchedule schedule : medicine.getSchedules()) {
            cancelScheduleAlarm(context, schedule.getId());
        }
    }

    public static void scheduleDoseTimeout(Context context, long doseId, long triggerAt) {
        AlarmScheduler.scheduleExact(context, triggerAt, AlarmReceiver.ACTION_DOSE_TIMEOUT,
                REQUEST_DOSE_TIMEOUT + (int) doseId, doseExtras(doseId));
    }

    public static void scheduleSnoozeEnd(Context context, long doseId, long triggerAt) {
        AlarmScheduler.scheduleExact(context, triggerAt, AlarmReceiver.ACTION_SNOOZE_END,
                REQUEST_SNOOZE_END + (int) doseId, doseExtras(doseId));
    }

    public static void cancelDoseAlarms(Context context, long doseId) {
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_DOSE_TIMEOUT,
                REQUEST_DOSE_TIMEOUT + (int) doseId);
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_SNOOZE_END,
                REQUEST_SNOOZE_END + (int) doseId);
    }

    public static void scheduleBatteryCheck(Context context) {
        if (!new Prefs(context).isBatteryAlertEnabled()) {
            AlarmScheduler.cancel(context, AlarmReceiver.ACTION_BATTERY_CHECK,
                    REQUEST_BATTERY_CHECK);
            return;
        }
        AlarmScheduler.scheduleExact(context, System.currentTimeMillis() + BATTERY_INTERVAL,
                AlarmReceiver.ACTION_BATTERY_CHECK, REQUEST_BATTERY_CHECK, null);
    }

    public static void scheduleAutoBackup(Context context) {
        long last = new Prefs(context).getLastAutoBackupAt();
        long next = Math.max(last + BACKUP_INTERVAL,
                System.currentTimeMillis() + DateUtils.MINUTE);
        AlarmScheduler.scheduleExact(context, next, AlarmReceiver.ACTION_AUTO_BACKUP,
                REQUEST_AUTO_BACKUP, null);
    }

    public static void scheduleSmsRetry(Context context, long alertId, int attempt) {
        Bundle extras = new Bundle();
        extras.putLong(AlarmReceiver.EXTRA_ALERT_ID, alertId);
        extras.putInt(AlarmReceiver.EXTRA_ATTEMPT, attempt);
        AlarmScheduler.scheduleExact(context,
                System.currentTimeMillis() + SmsHelper.RETRY_DELAY,
                AlarmReceiver.ACTION_SMS_RETRY, REQUEST_SMS_RETRY, extras);
    }

    private static void cancelScheduleAlarm(Context context, long scheduleId) {
        AlarmScheduler.cancel(context, AlarmReceiver.ACTION_DOSE_DUE,
                REQUEST_DOSE_DUE + (int) scheduleId);
    }

    private static Bundle doseExtras(long doseId) {
        Bundle extras = new Bundle();
        extras.putLong(AlarmReceiver.EXTRA_DOSE_ID, doseId);
        return extras;
    }
}
