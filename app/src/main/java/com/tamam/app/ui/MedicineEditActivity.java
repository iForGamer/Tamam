package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.textfield.TextInputLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.tamam.app.R;
import com.tamam.app.alarm.DoseManager;
import com.tamam.app.alarm.DoseScheduler;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.ui.common.Forms;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Validators;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class MedicineEditActivity extends BaseActivity {

    private static final String EXTRA_ID = "medicine_id";
    private static final String KEY_TIMES = "times";
    private static final String KEY_DAYS = "days";
    private static final String KEY_START = "start";
    private static final String KEY_END = "end";
    private static final String KEY_EDITING = "editing_time";
    private static final String TAG_TIME = "time_picker";
    private static final String TAG_START = "start_picker";
    private static final String TAG_END = "end_picker";
    private static final int MAX_TIMES = 6;
    private static final int[] DAY_NAMES = {R.string.day_monday, R.string.day_tuesday,
            R.string.day_wednesday, R.string.day_thursday, R.string.day_friday,
            R.string.day_saturday, R.string.day_sunday};
    private static final DayOfWeek[] DISPLAY_ORDER = {DayOfWeek.SUNDAY, DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY};

    private long medicineId;
    private ArrayList<String> times = new ArrayList<>();
    private int daysMask = MedicineSchedule.EVERY_DAY;
    private String startDay = DateUtils.today();
    private String endDay;
    // The time being changed while the picker is open. null means a new time is being added.
    private String editingTime;
    private boolean saving;

    private TextInputLayout nameLayout;
    private EditText nameInput;
    private EditText dosageInput;
    private EditText notesInput;
    private Button saveButton;

    public static Intent intent(Context context, long medicineId) {
        return new Intent(context, MedicineEditActivity.class).putExtra(EXTRA_ID, medicineId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_edit);
        medicineId = getIntent().getLongExtra(EXTRA_ID, 0);
        setUpToolbar(medicineId > 0 ? R.string.medicine_form_edit : R.string.medicine_form_add);
        nameLayout = findViewById(R.id.name_layout);
        nameInput = findViewById(R.id.name_input);
        dosageInput = findViewById(R.id.dosage_input);
        notesInput = findViewById(R.id.notes_input);
        saveButton = findViewById(R.id.save_button);
        if (savedInstanceState != null) {
            times = savedInstanceState.getStringArrayList(KEY_TIMES);
            daysMask = savedInstanceState.getInt(KEY_DAYS);
            startDay = savedInstanceState.getString(KEY_START);
            endDay = savedInstanceState.getString(KEY_END);
            editingTime = savedInstanceState.getString(KEY_EDITING);
        } else if (medicineId > 0) {
            loadMedicine();
        }
        createDayChips();
        Forms.onChange(nameInput, () -> {
            nameLayout.setError(Validators.isValidName(Forms.text(nameInput)) ? null
                    : getString(R.string.error_name_required));
            validate();
        });
        findViewById(R.id.add_time_button).setOnClickListener(view -> pickTime(null));
        findViewById(R.id.start_button).setOnClickListener(view ->
                pickDate(TAG_START, startDay));
        findViewById(R.id.end_button).setOnClickListener(view ->
                pickDate(TAG_END, endDay == null ? startDay : endDay));
        findViewById(R.id.clear_end_button).setOnClickListener(view -> {
            endDay = null;
            showDates();
        });
        saveButton.setOnClickListener(view -> save());
        reconnectPickers();
        showTimes();
        showDates();
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        validate();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putStringArrayList(KEY_TIMES, times);
        outState.putInt(KEY_DAYS, daysMask);
        outState.putString(KEY_START, startDay);
        outState.putString(KEY_END, endDay);
        outState.putString(KEY_EDITING, editingTime);
    }

    @Override
    protected boolean isFamilyScreen() {
        return true;
    }

    @Override
    protected FamilySession.Area familyArea() {
        return FamilySession.Area.MEDICINES;
    }

    private void loadMedicine() {
        AppExecutors.disk(() -> {
            Medicine medicine = new MedicineDao(DbHelper.get(this)).getById(medicineId);
            AppExecutors.main(() -> {
                if (medicine == null || isDestroyed()) {
                    return;
                }
                nameInput.setText(medicine.getName());
                dosageInput.setText(medicine.getDosage());
                notesInput.setText(medicine.getNotes());
                startDay = medicine.getStartDate();
                endDay = medicine.getEndDate();
                for (MedicineSchedule schedule : medicine.getSchedules()) {
                    times.add(schedule.getTimeOfDay());
                    daysMask = schedule.getDaysMask();
                }
                createDayChips();
                showTimes();
                showDates();
                validate();
            });
        });
    }

    private void createDayChips() {
        ChipGroup group = findViewById(R.id.days_group);
        group.removeAllViews();
        for (DayOfWeek day : DISPLAY_ORDER) {
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_day_chip, group, false);
            chip.setText(DAY_NAMES[day.getValue() - 1]);
            chip.setSaveEnabled(false);
            chip.setChecked(DoseScheduler.isOnDay(daysMask, day));
            chip.setOnCheckedChangeListener((button, checked) -> {
                daysMask = checked ? daysMask | DoseScheduler.dayBit(day)
                        : daysMask & ~DoseScheduler.dayBit(day);
                validate();
            });
            group.addView(chip);
        }
    }

    private void showTimes() {
        ChipGroup group = findViewById(R.id.times_group);
        group.removeAllViews();
        for (String time : times) {
            Chip chip = (Chip) getLayoutInflater()
                    .inflate(R.layout.item_time_chip, group, false);
            chip.setText(DateUtils.displayTime(time));
            chip.setContentDescription(
                    getString(R.string.medicine_change_time, DateUtils.displayTime(time)));
            chip.setCloseIconContentDescription(
                    getString(R.string.medicine_remove_time, DateUtils.displayTime(time)));
            // Tapping the time itself changes it. The x button still removes it.
            chip.setOnClickListener(view -> pickTime(time));
            chip.setOnCloseIconClickListener(view -> {
                times.remove(time);
                showTimes();
                validate();
            });
            group.addView(chip);
        }
    }

    private void showDates() {
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        ((Button) findViewById(R.id.start_button)).setText(getString(R.string.medicine_start,
                DateUtils.displayDay(startDay, locale)));
        ((Button) findViewById(R.id.end_button)).setText(endDay == null
                ? getString(R.string.medicine_no_end)
                : getString(R.string.medicine_end, DateUtils.displayDay(endDay, locale)));
        findViewById(R.id.clear_end_button)
                .setVisibility(endDay == null ? View.GONE : View.VISIBLE);
        validate();
    }

    // existing = the time to change, or null to add a new one.
    private void pickTime(String existing) {
        if (existing == null && times.size() >= MAX_TIMES) {
            Messages.show(saveButton, R.string.error_times_limit);
            return;
        }
        editingTime = existing;
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_12H)
                .setHour(existing == null ? 8 : DateUtils.hourOf(existing))
                .setMinute(existing == null ? 0 : DateUtils.minuteOf(existing))
                .build();
        connectTimePicker(picker);
        picker.show(getSupportFragmentManager(), TAG_TIME);
    }

    private void connectTimePicker(MaterialTimePicker picker) {
        picker.addOnPositiveButtonClickListener(view -> {
            String time = DateUtils.formatTime(picker.getHour(), picker.getMinute());
            String old = editingTime;
            editingTime = null;
            if (time.equals(old)) {
                return;
            }
            if (times.contains(time)) {
                Messages.show(saveButton, R.string.error_times_duplicate);
                return;
            }
            if (old != null) {
                times.remove(old);
            }
            times.add(time);
            Collections.sort(times);
            showTimes();
            validate();
        });
    }

    private void pickDate(String tag, String selected) {
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setSelection(DateUtils.toUtcDate(selected))
                .build();
        connectDatePicker(picker, tag);
        picker.show(getSupportFragmentManager(), tag);
    }

    private void connectDatePicker(MaterialDatePicker<Long> picker, String tag) {
        picker.addOnPositiveButtonClickListener(selection -> {
            if (TAG_START.equals(tag)) {
                startDay = DateUtils.fromUtcDate(selection);
            } else {
                endDay = DateUtils.fromUtcDate(selection);
            }
            showDates();
        });
    }

    @SuppressWarnings("unchecked")
    private void reconnectPickers() {
        Object timePicker = getSupportFragmentManager().findFragmentByTag(TAG_TIME);
        if (timePicker instanceof MaterialTimePicker) {
            connectTimePicker((MaterialTimePicker) timePicker);
        }
        for (String tag : new String[]{TAG_START, TAG_END}) {
            Object datePicker = getSupportFragmentManager().findFragmentByTag(tag);
            if (datePicker instanceof MaterialDatePicker) {
                connectDatePicker((MaterialDatePicker<Long>) datePicker, tag);
            }
        }
    }

    private boolean validate() {
        boolean nameValid = Validators.isValidName(Forms.text(nameInput));
        boolean timesValid = !times.isEmpty();
        boolean daysValid = daysMask != 0;
        boolean datesValid = Validators.isValidDateRange(startDay, endDay);
        showError(R.id.times_error, timesValid, R.string.error_times_required);
        showError(R.id.days_error, daysValid, R.string.error_days_required);
        showError(R.id.date_error, datesValid, R.string.error_end_before_start);
        boolean valid = nameValid && timesValid && daysValid && datesValid;
        saveButton.setEnabled(valid && !saving);
        return valid;
    }

    private void showError(int viewId, boolean valid, int message) {
        TextView error = findViewById(viewId);
        error.setText(message);
        error.setVisibility(valid ? View.GONE : View.VISIBLE);
    }

    private void save() {
        if (!validate()) {
            return;
        }
        saving = true;
        saveButton.setEnabled(false);
        Medicine medicine = new Medicine(Forms.text(nameInput), Forms.textOrNull(dosageInput),
                startDay);
        medicine.setId(medicineId);
        medicine.setNotes(Forms.textOrNull(notesInput));
        medicine.setEndDate(endDay);
        List<MedicineSchedule> schedules = new ArrayList<>();
        for (String time : times) {
            schedules.add(new MedicineSchedule(time, daysMask));
        }
        medicine.setSchedules(schedules);
        Context context = getApplicationContext();
        AppExecutors.disk(() -> {
            new DoseManager(context).saveMedicine(medicine);
            AppExecutors.main(this::finish);
        });
    }
}
