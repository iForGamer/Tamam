package com.tamam.app.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.tamam.app.R;
import com.tamam.app.service.FallDetectionService;

public class FallCountdownActivity extends BaseActivity {

    private static final String KEY_RESULT = "result";

    private int result;
    private CountDownTimer timer;

    private final BroadcastReceiver countdownEnded = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            showResult(intent.getBooleanExtra(FallDetectionService.EXTRA_ALERT_SENT, false)
                    ? R.string.fall_alerting : R.string.fall_confirmed);
        }
    };

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_fall_countdown);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        findViewById(R.id.ok_button).setOnClickListener(view -> {
            startService(new Intent(this, FallDetectionService.class)
                    .setAction(FallDetectionService.ACTION_IM_OK));
            showResult(R.string.fall_confirmed);
        });
        findViewById(R.id.close_button).setOnClickListener(view -> finish());
        if (savedInstanceState != null && savedInstanceState.getInt(KEY_RESULT) != 0) {
            showResult(savedInstanceState.getInt(KEY_RESULT));
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        long newEnd = intent.getLongExtra(FallDetectionService.EXTRA_ENDS_AT, 0);
        long currentEnd = getIntent().getLongExtra(FallDetectionService.EXTRA_ENDS_AT, 0);
        if (newEnd == currentEnd) {
            return;
        }
        setIntent(intent);
        result = 0;
        recreate();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, countdownEnded,
                new IntentFilter(FallDetectionService.ACTION_COUNTDOWN_ENDED),
                ContextCompat.RECEIVER_NOT_EXPORTED);
        if (result == 0) {
            startTimer();
        }
    }

    @Override
    protected void onStop() {
        unregisterReceiver(countdownEnded);
        stopTimer();
        super.onStop();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_RESULT, result);
    }

    private void startTimer() {
        long left = getIntent().getLongExtra(FallDetectionService.EXTRA_ENDS_AT, 0)
                - System.currentTimeMillis();
        if (left <= 0) {
            finish();
            return;
        }
        TextView seconds = findViewById(R.id.seconds_text);
        timer = new CountDownTimer(left, 200) {
            @Override
            public void onTick(long millisLeft) {
                seconds.setText(getString(R.string.fall_seconds,
                        (int) Math.ceil(millisLeft / 1000.0)));
            }

            @Override
            public void onFinish() {
                showResult(R.string.fall_alerting);
            }
        }.start();
    }

    private void showResult(int message) {
        if (result == R.string.fall_confirmed && message == R.string.fall_alerting) {
            return;
        }
        result = message;
        stopTimer();
        TextView question = findViewById(R.id.question_text);
        question.setText(message);
        question.setTextColor(ContextCompat.getColor(this,
                message == R.string.fall_confirmed ? R.color.success : R.color.danger));
        findViewById(R.id.seconds_text).setVisibility(View.GONE);
        findViewById(R.id.hint_text).setVisibility(View.GONE);
        findViewById(R.id.ok_button).setVisibility(View.GONE);
        findViewById(R.id.close_button).setVisibility(View.VISIBLE);
    }

    private void stopTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
