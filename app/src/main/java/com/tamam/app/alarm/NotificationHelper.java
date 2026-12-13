package com.tamam.app.alarm;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.os.Build;

import androidx.annotation.StringRes;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.tamam.app.R;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.ui.MainActivity;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.LocaleHelper;

public class NotificationHelper {

    public static final String CHANNEL_CHECKIN = "checkin_reminder";
    public static final String CHANNEL_MEDICINE = "medicine_reminder";
    public static final String CHANNEL_ALERTS = "alerts";
    public static final String CHANNEL_FALL_SERVICE = "fall_service";
    public static final String CHANNEL_FALL_ALERT = "fall_alert_v2";
    private static final String OLD_CHANNEL_FALL_ALERT = "fall_alert";

    public static final int ID_CHECKIN = 1;
    public static final int ID_FAMILY = 2;
    public static final int ID_SMS_OFF = 3;
    public static final int ID_FALL_ALERT = 4;
    public static final int ID_FALL_SERVICE = 5;
    private static final int ID_DOSE_BASE = 1_000;

    private static final long[] ALERT_VIBRATION = {0, 800, 400};

    private final Context context;
    private final Context texts;

    public NotificationHelper(Context context) {
        this.context = context.getApplicationContext();
        texts = LocaleHelper.localized(this.context);
    }

    public void createChannels() {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel(CHANNEL_CHECKIN,
                R.string.channel_checkin, NotificationManager.IMPORTANCE_HIGH));
        manager.createNotificationChannel(channel(CHANNEL_MEDICINE,
                R.string.channel_medicine, NotificationManager.IMPORTANCE_HIGH));
        manager.createNotificationChannel(channel(CHANNEL_ALERTS,
                R.string.channel_alerts, NotificationManager.IMPORTANCE_HIGH));
        manager.createNotificationChannel(channel(CHANNEL_FALL_SERVICE,
                R.string.channel_fall_service, NotificationManager.IMPORTANCE_LOW));
        NotificationChannel fall = channel(CHANNEL_FALL_ALERT, R.string.channel_fall_alert,
                NotificationManager.IMPORTANCE_HIGH);
        // One short tone. The spoken question (FallDetectionService) does the rest, so the
        // phone does not ring like an incoming call.
        fall.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        fall.setVibrationPattern(ALERT_VIBRATION);
        fall.enableVibration(true);
        manager.createNotificationChannel(fall);
        manager.deleteNotificationChannel(OLD_CHANNEL_FALL_ALERT);
    }

    public void showCheckinReminder() {
        show(ID_CHECKIN, builder(CHANNEL_CHECKIN,
                texts.getString(R.string.notification_checkin_title),
                texts.getString(R.string.notification_checkin_text))
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .addAction(0, texts.getString(R.string.action_im_ok),
                        action(NotificationActionReceiver.ACTION_CHECK_IN, 0)));
    }

    public void cancelCheckin() {
        NotificationManagerCompat.from(context).cancel(ID_CHECKIN);
        NotificationManagerCompat.from(context).cancel(ID_FAMILY);
    }

    public void showFamilyTold(@StringRes int text) {
        show(ID_FAMILY, builder(CHANNEL_ALERTS,
                texts.getString(R.string.notification_family_told_title), texts.getString(text))
                .addAction(0, texts.getString(R.string.action_im_ok),
                        action(NotificationActionReceiver.ACTION_CHECK_IN, 0)));
    }

    public void showFamilyUnreachable() {
        show(ID_FAMILY, builder(CHANNEL_ALERTS,
                texts.getString(R.string.notification_unreachable_title),
                texts.getString(R.string.notification_unreachable_text)));
    }

    public void showAutomaticSmsOff() {
        show(ID_SMS_OFF, builder(CHANNEL_ALERTS,
                texts.getString(R.string.notification_sms_off_title),
                texts.getString(R.string.notification_sms_off_text)));
    }

    public void showFallAlertSent() {
        show(ID_FALL_ALERT, builder(CHANNEL_ALERTS,
                texts.getString(R.string.notification_fall_sent_title),
                texts.getString(R.string.notification_fall_sent_text)));
    }

    public void showDose(DoseLog dose) {
        long id = dose.getId();
        String details = texts.getString(R.string.notification_dose_text,
                DateUtils.displayTime(dose.getScheduledAt()),
                dose.getMedicineDosage() == null ? "" : dose.getMedicineDosage()).trim();
        NotificationCompat.Builder builder = builder(CHANNEL_MEDICINE,
                texts.getString(R.string.notification_dose_title, dose.getMedicineName()),
                details)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setOnlyAlertOnce(true)
                .addAction(0, texts.getString(R.string.action_taken),
                        action(NotificationActionReceiver.ACTION_TAKEN, id));
        if (dose.getSnoozeCount() < DoseLogDao.MAX_SNOOZES) {
            builder.addAction(0, texts.getString(R.string.action_snooze),
                    action(NotificationActionReceiver.ACTION_SNOOZE, id));
        }
        show(ID_DOSE_BASE + (int) id, builder);
    }

    public void showDoseMissed(DoseLog dose) {
        show(ID_DOSE_BASE + (int) dose.getId(), builder(CHANNEL_MEDICINE,
                texts.getString(R.string.notification_dose_missed_title, dose.getMedicineName()),
                texts.getString(R.string.notification_dose_missed_text,
                        DateUtils.displayTime(dose.getScheduledAt())))
                .setOnlyAlertOnce(true));
    }

    public void cancelDose(long doseId) {
        NotificationManagerCompat.from(context).cancel(ID_DOSE_BASE + (int) doseId);
    }

    public Notification fallService() {
        return builder(CHANNEL_FALL_SERVICE,
                texts.getString(R.string.notification_fall_service_title),
                texts.getString(R.string.notification_fall_service_text))
                .setOngoing(true)
                .setAutoCancel(false)
                .build();
    }

    public void showFallCountdown(PendingIntent screen, PendingIntent imOk) {
        Notification notification = builder(CHANNEL_FALL_ALERT,
                texts.getString(R.string.fall_question),
                texts.getString(R.string.notification_fall_countdown_text))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(screen)
                .setFullScreenIntent(screen, true)
                .setOngoing(true)
                .addAction(0, texts.getString(R.string.action_im_ok), imOk)
                .build();
        post(ID_FALL_ALERT, notification);
    }

    public void cancelFallCountdown() {
        NotificationManagerCompat.from(context).cancel(ID_FALL_ALERT);
    }

    private NotificationChannel channel(String id, @StringRes int name, int importance) {
        return new NotificationChannel(id, texts.getString(name), importance);
    }

    private NotificationCompat.Builder builder(String channel, String title, String text) {
        PendingIntent openApp = PendingIntent.getActivity(context, 0,
                new Intent(context, MainActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                                | Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.primary))
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(openApp)
                .setAutoCancel(true);
    }

    private PendingIntent action(String action, long doseId) {
        Intent intent = new Intent(context, NotificationActionReceiver.class)
                .setAction(action)
                .putExtra(AlarmReceiver.EXTRA_DOSE_ID, doseId);
        return PendingIntent.getBroadcast(context, (int) doseId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    private void show(int id, NotificationCompat.Builder builder) {
        post(id, builder.build());
    }

    private void post(int id, Notification notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManagerCompat.from(context).notify(id, notification);
    }
}
