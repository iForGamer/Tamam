package com.tamam.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.tamam.app.R;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;
import com.tamam.app.util.Validators;

public class CheckinTimeFragment extends Fragment implements SetupStep {

    private static final String ARGUMENT_SAVE = "show_save";
    private static final String KEY_TIME = "time";
    private static final String TAG_PICKER = "checkin_time_picker";
    private static final int[] BUTTON_IDS = {R.id.deadline_30, R.id.deadline_60,
            R.id.deadline_90, R.id.deadline_120, R.id.deadline_180};
    private static final int[] MINUTES = {30, 60, 90, 120, 180};

    private String time;

    public CheckinTimeFragment() {
        super(R.layout.fragment_checkin_time);
    }

    static CheckinTimeFragment withSaveButton() {
        Bundle arguments = new Bundle();
        arguments.putBoolean(ARGUMENT_SAVE, true);
        CheckinTimeFragment fragment = new CheckinTimeFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Prefs prefs = new Prefs(requireContext());
        time = savedInstanceState == null ? prefs.getCheckinTime()
                : savedInstanceState.getString(KEY_TIME);
        RadioGroup group = view.findViewById(R.id.deadline_group);
        for (int i = 0; i < BUTTON_IDS.length; i++) {
            ((Button) view.findViewById(BUTTON_IDS[i]))
                    .setText(getString(R.string.deadline_option, MINUTES[i]));
            if (savedInstanceState == null && MINUTES[i] == prefs.getDeadlineMinutes()) {
                group.check(BUTTON_IDS[i]);
            }
        }
        group.setOnCheckedChangeListener((radioGroup, checkedId) -> showExplanation());
        view.findViewById(R.id.time_button).setOnClickListener(button -> pickTime());
        View save = view.findViewById(R.id.save_button);
        boolean showSave = getArguments() != null && getArguments().getBoolean(ARGUMENT_SAVE);
        save.setVisibility(showSave ? View.VISIBLE : View.GONE);
        save.setOnClickListener(button -> {
            if (save()) {
                Toast.makeText(requireContext(), R.string.checkin_saved, Toast.LENGTH_SHORT)
                        .show();
                requireActivity().finish();
            }
        });
        Object picker = getChildFragmentManager().findFragmentByTag(TAG_PICKER);
        if (picker instanceof MaterialTimePicker) {
            connect((MaterialTimePicker) picker);
        }
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        showExplanation();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_TIME, time);
    }

    @Override
    public void onNext(Runnable proceed) {
        if (save()) {
            proceed.run();
        }
    }

    private boolean save() {
        if (!Validators.isDeadlineWithinDay(time, selectedMinutes())) {
            showExplanation();
            return false;
        }
        Context context = requireContext().getApplicationContext();
        Prefs prefs = new Prefs(context);
        prefs.setCheckinTime(time);
        prefs.setDeadlineMinutes(selectedMinutes());
        AppExecutors.disk(() -> {
            ReminderManager.rescheduleAll(context);
            AppEvents.notifyChanged(context);
        });
        return true;
    }

    private void pickTime() {
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(DateUtils.hourOf(time))
                .setMinute(DateUtils.minuteOf(time))
                .build();
        connect(picker);
        picker.show(getChildFragmentManager(), TAG_PICKER);
    }

    private void connect(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(button -> {
            time = DateUtils.formatTime(picker.getHour(), picker.getMinute());
            showExplanation();
        });
    }

    private int selectedMinutes() {
        RadioGroup group = requireView().findViewById(R.id.deadline_group);
        for (int i = 0; i < BUTTON_IDS.length; i++) {
            if (group.getCheckedRadioButtonId() == BUTTON_IDS[i]) {
                return MINUTES[i];
            }
        }
        return Prefs.DEFAULT_DEADLINE_MINUTES;
    }

    private void showExplanation() {
        View view = requireView();
        ((Button) view.findViewById(R.id.time_button))
                .setText(getString(R.string.checkin_time_button, DateUtils.displayTime(time)));
        boolean valid = Validators.isDeadlineWithinDay(time, selectedMinutes());
        TextView explanation = view.findViewById(R.id.explanation_text);
        TextView error = view.findViewById(R.id.error_text);
        explanation.setVisibility(valid ? View.VISIBLE : View.GONE);
        error.setVisibility(valid ? View.GONE : View.VISIBLE);
        error.setText(R.string.error_deadline_midnight);
        if (valid) {
            long deadline = DateUtils.millisAt(DateUtils.today(), time)
                    + selectedMinutes() * DateUtils.MINUTE;
            explanation.setText(getString(R.string.checkin_explanation,
                    DateUtils.displayTime(deadline)));
        }
        view.findViewById(R.id.save_button).setEnabled(valid);
    }
}
