package com.tamam.app.ui;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.tamam.app.R;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Permissions;

public class HomeFragment extends Fragment {

    private static final long REFRESH_INTERVAL = 30_000L;
    private static final float PULSE_SCALE = 1.05f;
    private static final long PULSE_MILLIS = 700L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            viewModel.load();
            handler.postDelayed(this, REFRESH_INTERVAL);
        }
    };
    private final BroadcastReceiver dataChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            viewModel.load();
        }
    };

    private HomeViewModel viewModel;
    private ObjectAnimator pulse;

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        View okButton = view.findViewById(R.id.ok_button);
        okButton.setOnClickListener(button -> viewModel.checkIn());
        pulse = ObjectAnimator.ofPropertyValuesHolder(okButton,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, PULSE_SCALE),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, PULSE_SCALE));
        pulse.setDuration(PULSE_MILLIS);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        view.findViewById(R.id.emergency_button).setOnClickListener(button ->
                startActivity(new Intent(requireContext(), EmergencyActivity.class)));
        view.findViewById(R.id.map_button).setOnClickListener(button ->
                startActivity(new Intent(requireContext(), MapActivity.class)));
        view.findViewById(R.id.warning_button).setOnClickListener(button ->
                startActivity(ScreenActivity.intent(requireContext(),
                        ScreenActivity.SCREEN_PERMISSIONS)));
        viewModel.getData().observe(getViewLifecycleOwner(), this::render);
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                Messages.show(view, message);
                viewModel.messageShown();
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        AppEvents.register(requireContext(), dataChanged);
        showWarning();
        refresh.run();
    }

    @Override
    public void onPause() {
        requireContext().unregisterReceiver(dataChanged);
        handler.removeCallbacks(refresh);
        stopPulse();
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        stopPulse();
        pulse = null;
        super.onDestroyView();
    }

    private void render(HomeViewModel.HomeData data) {
        View view = requireView();
        Context context = requireContext();
        ((TextView) view.findViewById(R.id.date_text)).setText(DateUtils.displayDay(
                DateUtils.today(),
                getResources().getConfiguration().getLocales().get(0)));
        String title = StatusText.title(context, data.state, data.checkin, data.reminderAt);
        ((TextView) view.findViewById(R.id.status_text)).setText(title);
        TextView detail = view.findViewById(R.id.status_detail);
        boolean waiting = data.state == CheckinManager.State.WAITING;
        detail.setVisibility(waiting ? View.VISIBLE : View.GONE);
        detail.setText(getString(R.string.home_status_waiting_detail,
                DateUtils.displayTime(data.deadlineAt)));
        styleStatusCard(view, data.state);
        renderMedicine(view.findViewById(R.id.medicine_text), data);
        if (waiting && isResumed()) {
            if (!pulse.isStarted()) {
                pulse.start();
            }
        } else {
            stopPulse();
        }
    }

    private void styleStatusCard(View view, CheckinManager.State state) {
        int background = R.color.surface_container;
        int foreground = R.color.text_primary;
        int icon = R.drawable.ic_clock;
        if (state == CheckinManager.State.CHECKED_IN) {
            background = R.color.success;
            foreground = R.color.on_primary;
            icon = R.drawable.ic_check;
        } else if (state == CheckinManager.State.WAITING) {
            background = R.color.primary_container;
            foreground = R.color.on_primary_container;
        } else if (state == CheckinManager.State.SENDING_ALERT
                || state == CheckinManager.State.FAMILY_TOLD) {
            background = R.color.warning;
            foreground = R.color.on_primary;
            icon = R.drawable.ic_warning;
        } else if (state == CheckinManager.State.FAMILY_UNREACHABLE) {
            background = R.color.danger;
            foreground = R.color.on_danger;
            icon = R.drawable.ic_error;
        }
        MaterialCardView card = view.findViewById(R.id.status_card);
        card.setCardBackgroundColor(color(background));
        ImageView statusIcon = view.findViewById(R.id.status_icon);
        statusIcon.setImageResource(icon);
        statusIcon.setImageTintList(ColorStateList.valueOf(color(foreground)));
        ((TextView) view.findViewById(R.id.status_text)).setTextColor(color(foreground));
        ((TextView) view.findViewById(R.id.status_detail)).setTextColor(color(foreground));
    }

    private void renderMedicine(TextView text, HomeViewModel.HomeData data) {
        if (data.dueMedicine != null) {
            text.setText(getString(R.string.home_due_medicine, data.dueMedicine));
        } else if (data.nextMedicine != null) {
            text.setText(getString(R.string.home_next_medicine, data.nextMedicine,
                    DateUtils.displayTime(data.nextMedicineAt)));
        } else {
            text.setText(R.string.home_no_medicine);
        }
    }

    private void showWarning() {
        MaterialButton warning = requireView().findViewById(R.id.warning_button);
        int message = 0;
        if (!Permissions.canShowNotifications(requireContext())) {
            message = R.string.home_warning_notifications;
        } else if (!Permissions.canSendSms(requireContext())) {
            message = R.string.home_warning_sms;
        } else if (!Permissions.canScheduleExactAlarms(requireContext())) {
            message = R.string.home_warning_exact;
        }
        warning.setVisibility(message == 0 ? View.GONE : View.VISIBLE);
        if (message != 0) {
            warning.setText(message);
        }
    }

    private void stopPulse() {
        if (pulse != null) {
            pulse.cancel();
            View target = (View) pulse.getTarget();
            if (target != null) {
                target.setScaleX(1f);
                target.setScaleY(1f);
            }
        }
    }

    private int color(@ColorRes int resource) {
        return ContextCompat.getColor(requireContext(), resource);
    }
}
