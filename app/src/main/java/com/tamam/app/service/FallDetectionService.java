package com.tamam.app.service;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;

import com.tamam.app.R;
import com.tamam.app.alarm.NotificationHelper;
import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.LocationHelper;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.ui.FallCountdownActivity;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.LocaleHelper;
import com.tamam.app.util.Prefs;
import com.tamam.app.util.Speaker;

public class FallDetectionService extends Service implements SensorEventListener {

    public static final String ACTION_IM_OK = "com.tamam.app.FALL_IM_OK";
    public static final String ACTION_SIMULATE = "com.tamam.app.FALL_SIMULATE";
    public static final String ACTION_COUNTDOWN_ENDED = "com.tamam.app.FALL_COUNTDOWN_ENDED";
    public static final String EXTRA_ENDS_AT = "ends_at";
    public static final String EXTRA_ALERT_SENT = "alert_sent";

    private static final String TAG = "FallDetectionService";
    private static final long LOCATION_LIMIT = 5_000L;
    private static final long[] VIBRATION = {0, 800, 400};

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private HandlerThread sensorThread;
    private FallDetector detector;
    private PowerManager.WakeLock wakeLock;
    private CountDownTimer countdown;
    private boolean listening;

    public static void start(Context context) {
        send(context, null);
    }

    public static boolean isSupported(Context context) {
        return context.getSystemService(SensorManager.class)
                .getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null;
    }

    public static void startIfEnabled(Context context) {
        Prefs prefs = new Prefs(context);
        if (prefs.isOnboardingDone() && prefs.isFallDetectionEnabled()) {
            start(context);
        }
    }

    public static void simulate(Context context) {
        send(context, ACTION_SIMULATE);
    }

    public static void stop(Context context) {
        context.stopService(new Intent(context, FallDetectionService.class));
    }

    private static void send(Context context, String action) {
        try {
            ContextCompat.startForegroundService(context,
                    new Intent(context, FallDetectionService.class).setAction(action));
        } catch (IllegalStateException | SecurityException e) {
            Log.w(TAG, "The fall detection service could not start", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!enterForeground()) {
            stopSelf();
            return START_NOT_STICKY;
        }
        String action = intent == null ? null : intent.getAction();
        if (ACTION_IM_OK.equals(action)) {
            confirmSafe();
        } else if (ACTION_SIMULATE.equals(action)) {
            startCountdown();
        }
        if (new Prefs(this).isFallDetectionEnabled()) {
            startListening();
        } else {
            stopListening();
            stopIfIdle();
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        stopListening();
        if (countdown != null) {
            countdown.cancel();
            countdown = null;
            stopWarning();
        }
        super.onDestroy();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (detector.onSample(event.timestamp / 1_000_000, event.values[0], event.values[1],
                event.values[2])) {
            mainHandler.post(this::startCountdown);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private boolean enterForeground() {
        try {
            ServiceCompat.startForeground(this, NotificationHelper.ID_FALL_SERVICE,
                    new NotificationHelper(this).fallService(),
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
                            ? ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE : 0);
            return true;
        } catch (IllegalStateException | SecurityException e) {
            Log.w(TAG, "Foreground start was refused", e);
            return false;
        }
    }

    @SuppressLint("WakelockTimeout")
    private void startListening() {
        SensorManager sensors = getSystemService(SensorManager.class);
        Sensor accelerometer = sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (accelerometer == null) {
            stopSelf();
            return;
        }
        if (listening) {
            sensors.unregisterListener(this);
        } else {
            sensorThread = new HandlerThread(TAG);
            sensorThread.start();
            wakeLock = getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tamam:fall");
            wakeLock.acquire();
        }
        detector = new FallDetector(impactThreshold(new Prefs(this).getFallSensitivity()));
        sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME,
                new Handler(sensorThread.getLooper()));
        listening = true;
    }

    private void stopListening() {
        if (!listening) {
            return;
        }
        getSystemService(SensorManager.class).unregisterListener(this);
        sensorThread.quitSafely();
        if (wakeLock.isHeld()) {
            wakeLock.release();
        }
        listening = false;
    }

    private double impactThreshold(int sensitivity) {
        if (sensitivity == Prefs.SENSITIVITY_LOW) {
            return FallConfig.IMPACT_LOW_SENSITIVITY;
        }
        if (sensitivity == Prefs.SENSITIVITY_HIGH) {
            return FallConfig.IMPACT_HIGH_SENSITIVITY;
        }
        return FallConfig.IMPACT_MEDIUM_SENSITIVITY;
    }

    private void startCountdown() {
        if (countdown != null) {
            return;
        }
        long endsAt = System.currentTimeMillis() + FallConfig.COUNTDOWN_MILLIS;
        Intent screen = new Intent(this, FallCountdownActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(EXTRA_ENDS_AT, endsAt);
        PendingIntent openScreen = PendingIntent.getActivity(this, 0, screen,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        PendingIntent imOk = PendingIntent.getService(this, 0,
                new Intent(this, FallDetectionService.class).setAction(ACTION_IM_OK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        new NotificationHelper(this).showFallCountdown(openScreen, imOk);
        Vibrator vibrator = getSystemService(Vibrator.class);
        vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION, 0));
        countdown = new CountDownTimer(FallConfig.COUNTDOWN_MILLIS, 1_000) {
            @Override
            public void onTick(long millisUntilFinished) {
                // Ask again every 10 seconds, so the question is heard even if missed.
                long elapsed = Math.round((FallConfig.COUNTDOWN_MILLIS - millisUntilFinished)
                        / 1000.0);
                if (elapsed > 0 && elapsed % 10 == 0) {
                    speakQuestion(false);
                }
            }

            @Override
            public void onFinish() {
                countdown = null;
                stopWarning();
                sendFallAlert();
            }
        }.start();
        speakQuestion(true);
        startActivity(screen);
    }

    // The fall question is always spoken, even when "Read reminders aloud" is off,
    // because this is a safety alarm.
    private void speakQuestion(boolean withInstructions) {
        Context texts = LocaleHelper.localized(this);
        String text = texts.getString(R.string.fall_question);
        if (withInstructions) {
            text += " " + texts.getString(R.string.notification_fall_countdown_text);
        }
        Speaker.speak(this, text, true, () -> { });
    }

    private void confirmSafe() {
        if (countdown == null) {
            return;
        }
        countdown.cancel();
        countdown = null;
        stopWarning();
        Context context = getApplicationContext();
        AppExecutors.disk(() -> {
            AlertLog alert = new AlertLog(AlertType.FALL, DateUtils.today(),
                    System.currentTimeMillis(), new AlertMessages(context).fallCancelled(), 0);
            alert.setOutcome(AlertOutcome.CANCELLED);
            new AlertDao(DbHelper.get(context)).insert(alert);
            AppEvents.notifyChanged(context);
        });
        announceEnd(false);
    }

    private void sendFallAlert() {
        Context context = getApplicationContext();
        announceEnd(true);
        LocationHelper.getLocation(context, LOCATION_LIMIT, location -> AppExecutors.disk(() -> {
            new NotificationHelper(context).showFallAlertSent();
            SmsHelper.sendAlert(context, AlertType.FALL,
                    new AlertMessages(context).fall(System.currentTimeMillis(), location),
                    new ContactDao(DbHelper.get(context)).getAlertRecipients(), location);
            AppExecutors.main(this::stopIfIdle);
        }));
    }

    private void stopWarning() {
        getSystemService(Vibrator.class).cancel();
        new NotificationHelper(this).cancelFallCountdown();
    }

    private void announceEnd(boolean alertSent) {
        sendBroadcast(new Intent(ACTION_COUNTDOWN_ENDED)
                .setPackage(getPackageName())
                .putExtra(EXTRA_ALERT_SENT, alertSent));
        if (!alertSent) {
            stopIfIdle();
        }
    }

    private void stopIfIdle() {
        if (countdown == null && !new Prefs(this).isFallDetectionEnabled()) {
            stopSelf();
        }
    }
}
