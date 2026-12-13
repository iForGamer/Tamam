package com.tamam.app.comms;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.telephony.SmsManager;
import android.util.Log;

import androidx.annotation.Nullable;

import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.alarm.NotificationHelper;
import com.tamam.app.alarm.ReminderManager;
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
import com.tamam.app.util.Permissions;
import com.tamam.app.util.Validators;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SmsHelper {

    public static final int MAX_RETRIES = 3;
    public static final long RETRY_DELAY = 2 * DateUtils.MINUTE;

    private static final String TAG = "SmsHelper";

    private SmsHelper() {
    }

    public static long sendAlert(Context context, AlertType type, String text,
                                 List<Contact> recipients, @Nullable Location location) {
        long id = createAlert(context, type, DateUtils.today(), text, recipients, location);
        if (id != -1) {
            dispatch(context, id, recipients, 0);
        }
        return id;
    }

    public static long createAlert(Context context, AlertType type, String day, String text,
                                   List<Contact> recipients, @Nullable Location location) {
        AlertLog alert = new AlertLog(type, day, System.currentTimeMillis(), text,
                withValidNumbers(recipients).size());
        if (location != null) {
            alert.setLatitude(location.getLatitude());
            alert.setLongitude(location.getLongitude());
        }
        return alerts(context).insert(alert);
    }

    public static void dispatch(Context context, long alertId, List<Contact> recipients,
                                int attempt) {
        AlertLog alert = alerts(context).getById(alertId);
        if (alert == null) {
            return;
        }
        List<Contact> valid = withValidNumbers(recipients);
        if (valid.isEmpty() || !Permissions.canSendSms(context)) {
            alerts(context).updateOutcome(alertId, AlertOutcome.FAILED);
            if (!Permissions.canSendSms(context)) {
                new NotificationHelper(context).showAutomaticSmsOff();
            }
            handleFailure(context, alert, attempt);
            return;
        }
        for (int position = 0; position < valid.size(); position++) {
            sendOne(context, alert, valid.get(position), position, attempt);
        }
        AppEvents.notifyChanged(context);
    }

    public static void retry(Context context, long alertId, int attempt) {
        AlertLog alert = alerts(context).getById(alertId);
        if (alert == null || alert.getOutcome() == AlertOutcome.SENT) {
            return;
        }
        if (alert.getType() == AlertType.MISSED_CHECKIN) {
            Checkin checkin = new CheckinDao(DbHelper.get(context)).get(alert.getDay());
            if (checkin != null && checkin.getStatus() == CheckinStatus.CHECKED_IN) {
                alerts(context).updateOutcome(alertId, AlertOutcome.CANCELLED);
                AppEvents.notifyChanged(context);
                return;
            }
        }
        List<Contact> recipients =
                new ContactDao(DbHelper.get(context)).getAlertRecipients();
        alerts(context).resetForRetry(alertId, withValidNumbers(recipients).size());
        dispatch(context, alertId, recipients, attempt);
    }

    static void onSendResult(Context context, long alertId, int attempt, boolean sent) {
        AlertDao dao = alerts(context);
        AlertLog alert = dao.getById(alertId);
        if (alert == null || alert.getOutcome() == AlertOutcome.SENT) {
            return;
        }
        if (sent) {
            dao.updateOutcome(alertId, AlertOutcome.SENT);
            if (alert.getType() == AlertType.MISSED_CHECKIN) {
                new CheckinManager(context).onMissedAlertSent(alert);
            }
        } else if (alert.getOutcome() == AlertOutcome.PENDING
                && dao.addFailure(alertId) >= alert.getRecipients()) {
            dao.updateOutcome(alertId, AlertOutcome.FAILED);
            handleFailure(context, alert, attempt);
        }
        AppEvents.notifyChanged(context);
    }

    private static void handleFailure(Context context, AlertLog alert, int attempt) {
        NotificationHelper notifications = new NotificationHelper(context);
        if (alert.getType() == AlertType.MISSED_CHECKIN) {
            notifications.showFamilyUnreachable();
            if (attempt < MAX_RETRIES) {
                ReminderManager.scheduleSmsRetry(context, alert.getId(), attempt + 1);
            }
        } else if (alert.getType() == AlertType.EMERGENCY
                || alert.getType() == AlertType.FALL) {
            notifications.showFamilyUnreachable();
        }
        AppEvents.notifyChanged(context);
    }

    private static void sendOne(Context context, AlertLog alert, Contact contact, int position,
                                int attempt) {
        try {
            SmsManager manager = smsManager(context);
            PendingIntent result =
                    sentIntent(context, alert.getId(), contact.getId(), position, attempt);
            ArrayList<String> parts = joinedParts(manager, alert.getMessage());
            if (parts == null) {
                sendSeparately(manager, contact.getPhone(),
                        SmsSplitter.split(alert.getMessage()), result);
                return;
            }
            ArrayList<PendingIntent> sentIntents =
                    new ArrayList<>(Collections.nCopies(parts.size(), (PendingIntent) null));
            sentIntents.set(parts.size() - 1, result);
            manager.sendMultipartTextMessage(contact.getPhone(), null, parts, sentIntents, null);
        } catch (RuntimeException e) {
            Log.w(TAG, "Sending a message failed", e);
            onSendResult(context, alert.getId(), attempt, false);
        }
    }

    private static ArrayList<String> joinedParts(SmsManager manager, String message) {
        try {
            return manager.divideMessage(message);
        } catch (SecurityException e) {
            Log.i(TAG, "The phone does not allow joined messages, sending them one by one");
            return null;
        }
    }

    private static void sendSeparately(SmsManager manager, String phone, List<String> parts,
                                       PendingIntent lastResult) {
        for (int i = 0; i < parts.size(); i++) {
            manager.sendTextMessage(phone, null, parts.get(i),
                    i == parts.size() - 1 ? lastResult : null, null);
        }
    }

    private static PendingIntent sentIntent(Context context, long alertId, long contactId,
                                            int position, int attempt) {
        Intent intent = new Intent(context, SmsStatusReceiver.class)
                .setData(Uri.parse("tamam://sms/" + alertId + "/" + attempt + "/" + position))
                .putExtra(SmsStatusReceiver.EXTRA_ALERT_ID, alertId)
                .putExtra(SmsStatusReceiver.EXTRA_CONTACT_ID, contactId)
                .putExtra(SmsStatusReceiver.EXTRA_ATTEMPT, attempt);
        return PendingIntent.getBroadcast(context, position, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @SuppressWarnings("deprecation")
    private static SmsManager smsManager(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return context.getSystemService(SmsManager.class);
        }
        return SmsManager.getDefault();
    }

    private static List<Contact> withValidNumbers(List<Contact> contacts) {
        List<Contact> valid = new ArrayList<>();
        for (Contact contact : contacts) {
            if (Validators.isValidPhone(contact.getPhone())) {
                valid.add(contact);
            }
        }
        return valid;
    }

    private static AlertDao alerts(Context context) {
        return new AlertDao(DbHelper.get(context));
    }
}
