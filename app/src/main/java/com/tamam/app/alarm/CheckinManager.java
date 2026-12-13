package com.tamam.app.alarm;

import android.content.Context;

import com.tamam.app.R;
import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.Contact;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

import java.util.List;

public class CheckinManager {

    public enum Result {
        CHECKED_IN,
        CHECKED_IN_LATE,
        ALREADY_CHECKED_IN
    }

    public enum State {
        STARTS_TOMORROW,
        BEFORE_REMINDER,
        WAITING,
        CHECKED_IN,
        SENDING_ALERT,
        FAMILY_TOLD,
        FAMILY_UNREACHABLE
    }

    private final Context context;
    private final Prefs prefs;
    private final DbHelper helper;
    private final CheckinDao checkins;
    private final AlertDao alerts;

    public CheckinManager(Context context) {
        this.context = context.getApplicationContext();
        prefs = new Prefs(this.context);
        helper = DbHelper.get(this.context);
        checkins = new CheckinDao(helper);
        alerts = new AlertDao(helper);
    }

    public long reminderTimeFor(String day) {
        if (isDemoDay(day)) {
            return prefs.getDemoReminderAt();
        }
        return DateUtils.millisAt(day, prefs.getCheckinTime());
    }

    public long deadlineFor(String day) {
        return CheckinRules.deadlineAfter(reminderTimeFor(day), prefs.getDeadlineMinutes(),
                isDemoDay(day));
    }

    public boolean isMonitored(String day) {
        return CheckinRules.isMonitored(day, prefs.getMonitoringStartDay());
    }

    public void refreshTodayDeadline() {
        String today = DateUtils.today();
        long deadline = deadlineFor(today);
        if (deadline > System.currentTimeMillis()) {
            checkins.updateDeadline(today, deadline);
        }
    }

    public Result checkIn() {
        String today = DateUtils.today();
        long now = System.currentTimeMillis();
        Checkin checkin = checkins.getOrCreate(today,
                isMonitored(today) ? deadlineFor(today) : DateUtils.endOfDay(today));
        if (!checkins.markCheckedIn(today, now)) {
            return Result.ALREADY_CHECKED_IN;
        }
        new NotificationHelper(context).cancelCheckin();
        if (prefs.isOnboardingDone()) {
            ReminderManager.scheduleCheckinAlarms(context);
        }
        if (checkin.getAlertSentAt() > 0) {
            sendUpdate();
        }
        AppEvents.notifyChanged(context);
        return now > checkin.getDeadlineAt() ? Result.CHECKED_IN_LATE : Result.CHECKED_IN;
    }

    public void evaluateToday() {
        if (!prefs.isOnboardingDone()) {
            return;
        }
        String today = DateUtils.today();
        recordPastDays(today);
        if (!isMonitored(today)) {
            return;
        }
        Checkin checkin = checkins.getOrCreate(today, deadlineFor(today));
        boolean overdue = CheckinRules.shouldMarkMissed(checkin.getStatus(),
                System.currentTimeMillis(), checkin.getDeadlineAt());
        boolean alertLost = checkin.getStatus() == CheckinStatus.MISSED
                && !alerts.existsMissedAlert(today);
        if (overdue || alertLost) {
            markMissedAndAlert(today, checkin.getDeadlineAt());
        }
    }

    public State currentState() {
        String today = DateUtils.today();
        Checkin checkin = checkins.get(today);
        if (checkin != null && checkin.getStatus() == CheckinStatus.CHECKED_IN) {
            return State.CHECKED_IN;
        }
        if (checkin != null && checkin.getStatus() == CheckinStatus.MISSED) {
            if (checkin.getAlertSentAt() > 0) {
                return State.FAMILY_TOLD;
            }
            AlertLog alert = alerts.getMissedAlert(today);
            return alert != null && alert.getOutcome() == AlertOutcome.FAILED
                    ? State.FAMILY_UNREACHABLE : State.SENDING_ALERT;
        }
        long now = System.currentTimeMillis();
        if (!isMonitored(today) && now >= deadlineFor(today)) {
            return State.STARTS_TOMORROW;
        }
        return now < reminderTimeFor(today) ? State.BEFORE_REMINDER : State.WAITING;
    }

    public void showReminder() {
        String today = DateUtils.today();
        if (!prefs.isOnboardingDone() || !isMonitored(today)) {
            return;
        }
        Checkin checkin = checkins.getOrCreate(today, deadlineFor(today));
        if (checkin.getStatus() == CheckinStatus.PENDING) {
            new NotificationHelper(context).showCheckinReminder();
            AppEvents.notifyChanged(context);
        }
    }

    public void onMissedAlertSent(AlertLog alert) {
        if (!checkins.setAlertSentAt(alert.getDay(), System.currentTimeMillis())) {
            return;
        }
        Checkin checkin = checkins.get(alert.getDay());
        if (checkin.getStatus() == CheckinStatus.CHECKED_IN) {
            sendUpdate();
        } else {
            new NotificationHelper(context).showFamilyTold(
                    alert.getDay().equals(DateUtils.today())
                            ? R.string.notification_family_told_text
                            : R.string.notification_family_told_past_text);
        }
        AppEvents.notifyChanged(context);
    }

    public void startMonitoring() {
        String today = DateUtils.today();
        long now = System.currentTimeMillis();
        prefs.setMonitoringStartDay(
                CheckinRules.firstMonitoredDay(today, now, deadlineFor(today)));
        prefs.setLastDoseSyncAt(now);
        prefs.setOnboardingDone(true);
        ReminderManager.rescheduleAll(context);
        AppEvents.notifyChanged(context);
    }

    public void restartToday() {
        String today = DateUtils.today();
        helper.runInTransaction(() -> {
            checkins.delete(today);
            alerts.delete(today, AlertType.MISSED_CHECKIN);
            alerts.delete(today, AlertType.CHECKIN_UPDATE);
        });
        prefs.setDemoReminderAt(System.currentTimeMillis() + CheckinRules.DEMO_REMINDER_DELAY);
        prefs.setMonitoringStartDay(today);
        new NotificationHelper(context).cancelCheckin();
        ReminderManager.rescheduleAll(context);
        AppEvents.notifyChanged(context);
    }

    /**
     * Presentation helper: acts as if today's deadline has just passed without a check-in.
     * Marks today as missed and sends the missed check-in alert to the family contacts.
     */
    public void simulateMissedCheckin() {
        String today = DateUtils.today();
        helper.runInTransaction(() -> {
            checkins.delete(today);
            alerts.delete(today, AlertType.MISSED_CHECKIN);
            alerts.delete(today, AlertType.CHECKIN_UPDATE);
        });
        String start = prefs.getMonitoringStartDay();
        if (start == null || start.compareTo(today) > 0) {
            prefs.setMonitoringStartDay(today);
        }
        new NotificationHelper(context).cancelCheckin();
        long now = System.currentTimeMillis();
        checkins.getOrCreate(today, now);
        markMissedAndAlert(today, now);
    }

    /** Presentation helper: shows the daily check-in notification right now. */
    public void showReminderNow() {
        new NotificationHelper(context).showCheckinReminder();
    }

    public void setDemoMode(boolean enabled) {
        prefs.setDemoMode(enabled);
        if (enabled) {
            restartToday();
        } else {
            prefs.setDemoReminderAt(0);
            ReminderManager.rescheduleAll(context);
            AppEvents.notifyChanged(context);
        }
    }

    private boolean isDemoDay(String day) {
        return CheckinRules.isDemoDay(day, prefs.isDemoMode(), prefs.getDemoReminderAt());
    }

    private void recordPastDays(String today) {
        String yesterday = DateUtils.plusDays(today, -1);
        for (String day : CheckinRules.pastDaysToReview(prefs.getMonitoringStartDay(), today)) {
            Checkin checkin = checkins.getOrCreate(day, deadlineFor(day));
            if (checkin.getStatus() != CheckinStatus.PENDING) {
                continue;
            }
            if (day.equals(yesterday)) {
                markMissedAndAlert(day, checkin.getDeadlineAt());
            } else {
                checkins.markMissed(day);
            }
        }
    }

    private void markMissedAndAlert(String day, long deadlineAt) {
        List<Contact> recipients = new ContactDao(helper).getAlertRecipients();
        String message = new AlertMessages(context).missedCheckin(day, deadlineAt);
        long[] alertId = {-1};
        helper.runInTransaction(() -> {
            checkins.markMissed(day);
            alertId[0] = SmsHelper.createAlert(context, AlertType.MISSED_CHECKIN, day, message,
                    recipients, null);
        });
        if (alertId[0] != -1) {
            SmsHelper.dispatch(context, alertId[0], recipients, 0);
        }
        AppEvents.notifyChanged(context);
    }

    private void sendUpdate() {
        SmsHelper.sendAlert(context, AlertType.CHECKIN_UPDATE,
                new AlertMessages(context).checkinUpdate(),
                new ContactDao(helper).getAlertRecipients(), null);
    }
}
