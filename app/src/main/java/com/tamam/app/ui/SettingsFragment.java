package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.tamam.app.BuildConfig;
import com.tamam.app.R;
import com.tamam.app.alarm.NotificationHelper;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.service.FallDetectionService;
import com.tamam.app.ui.common.ChoiceDialogFragment;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Permissions;
import com.tamam.app.util.Prefs;

public class SettingsFragment extends Fragment {

    private static final String REQUEST_SENSITIVITY = "sensitivity";
    private static final String REQUEST_THRESHOLD = "threshold";
    private static final String REQUEST_TEXT_SIZE = "text_size";
    private static final String REQUEST_LANGUAGE = "language";
    private static final int[] THRESHOLDS = {10, 15, 20, 25, 30};
    private static final int[] SENSITIVITY_NAMES = {R.string.sensitivity_low,
            R.string.sensitivity_medium, R.string.sensitivity_high};
    private static final int[] TEXT_SIZE_NAMES = {R.string.text_normal, R.string.text_large,
            R.string.text_extra_large};
    private static final String[] LANGUAGES = {Prefs.LANGUAGE_ENGLISH, Prefs.LANGUAGE_ARABIC};

    private Prefs prefs;
    private SettingsViewModel viewModel;

    public SettingsFragment() {
        super(R.layout.fragment_settings);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        prefs = new Prefs(requireContext());
        viewModel = new ViewModelProvider(this).get(SettingsViewModel.class);
        viewModel.getMessage().observe(getViewLifecycleOwner(), message -> {
            if (message != null) {
                bind();
                Messages.show(view, message);
                viewModel.messageShown();
            }
        });
        onClick(R.id.row_checkin, () -> openScreen(ScreenActivity.SCREEN_CHECKIN_TIME));
        onClick(R.id.row_contacts, () -> openScreen(ScreenActivity.SCREEN_CONTACTS));
        onClick(R.id.row_medicines, () -> ((MainActivity) requireActivity()).openMedicines());
        onClick(R.id.row_permissions, () -> openScreen(ScreenActivity.SCREEN_PERMISSIONS));
        onClick(R.id.row_pin, () -> startActivity(PinActivity.changeIntent(requireContext())));
        onClick(R.id.row_backup, () ->
                startActivity(new Intent(requireContext(), BackupActivity.class)));
        onClick(R.id.row_sensitivity, () -> choose(REQUEST_SENSITIVITY,
                R.string.settings_sensitivity, names(SENSITIVITY_NAMES),
                prefs.getFallSensitivity()));
        onClick(R.id.row_threshold, () -> choose(REQUEST_THRESHOLD, R.string.settings_threshold,
                thresholdNames(), thresholdIndex()));
        onClick(R.id.row_text_size, () -> choose(REQUEST_TEXT_SIZE, R.string.settings_text_size,
                names(TEXT_SIZE_NAMES), prefs.getTextScale()));
        onClick(R.id.row_language, () -> choose(REQUEST_LANGUAGE, R.string.settings_language,
                languageNames(), languageIndex()));
        onClick(R.id.version_text, viewModel::countVersionTap);
        onClick(R.id.demo_reset_button, viewModel::restartToday);
        onClick(R.id.load_demo_button, viewModel::loadDemoData);
        onClick(R.id.simulate_fall_button, () ->
                FallDetectionService.simulate(requireContext()));
        onClick(R.id.simulate_missed_button, viewModel::simulateMissedCheckin);
        onClick(R.id.simulate_reminder_button, viewModel::showCheckinReminder);
        onClick(R.id.simulate_dose_button, viewModel::simulateDose);
        onClick(R.id.simulate_missed_dose_button, viewModel::simulateMissedDose);
        onClick(R.id.simulate_battery_button, viewModel::simulateLowBattery);
        listen(REQUEST_SENSITIVITY, index -> {
            prefs.setFallSensitivity(index);
            FallDetectionService.startIfEnabled(requireContext());
            bind();
        });
        listen(REQUEST_THRESHOLD, index -> {
            prefs.setBatteryThreshold(THRESHOLDS[index]);
            bind();
        });
        listen(REQUEST_TEXT_SIZE, index -> {
            if (index != prefs.getTextScale()) {
                prefs.setTextScale(index);
                requireActivity().recreate();
            }
        });
        listen(REQUEST_LANGUAGE, index -> changeLanguage(LANGUAGES[index]));
    }

    @Override
    public void onResume() {
        super.onResume();
        bind();
    }

    private void bind() {
        row(R.id.row_checkin, R.string.settings_checkin, getString(
                R.string.settings_checkin_value,
                DateUtils.displayTime(prefs.getCheckinTime()),
                prefs.getDeadlineMinutes()));
        row(R.id.row_contacts, R.string.settings_contacts,
                getString(R.string.settings_contacts_value));
        row(R.id.row_medicines, R.string.settings_medicines,
                getString(R.string.settings_medicines_value));
        row(R.id.row_sensitivity, R.string.settings_sensitivity,
                getString(SENSITIVITY_NAMES[prefs.getFallSensitivity()]));
        row(R.id.row_threshold, R.string.settings_threshold,
                getString(R.string.percent_value, prefs.getBatteryThreshold()));
        row(R.id.row_text_size, R.string.settings_text_size,
                getString(TEXT_SIZE_NAMES[prefs.getTextScale()]));
        row(R.id.row_language, R.string.settings_language, languageNames()[languageIndex()]);
        row(R.id.row_permissions, R.string.settings_permissions,
                getString(R.string.settings_permissions_value));
        row(R.id.row_pin, R.string.settings_change_pin,
                getString(R.string.settings_change_pin_value));
        row(R.id.row_backup, R.string.settings_backup,
                getString(R.string.settings_backup_value, lastBackup()));
        toggle(R.id.fall_switch, prefs.isFallDetectionEnabled(), this::setFallDetection);
        toggle(R.id.battery_switch, prefs.isBatteryAlertEnabled(), this::setBatteryAlert);
        toggle(R.id.missed_notice_switch, prefs.isMissedDoseNoticeEnabled(),
                prefs::setMissedDoseNoticeEnabled);
        toggle(R.id.read_aloud_switch, prefs.isReadAloudEnabled(), prefs::setReadAloudEnabled);
        visible(R.id.sensitivity_block, prefs.isFallDetectionEnabled());
        visible(R.id.threshold_block, prefs.isBatteryAlertEnabled());
        // The presentation tools show in demo mode (tap the version text 5 times) and in
        // debug builds. The restart button only makes sense in demo mode.
        visible(R.id.demo_section, prefs.isDemoMode() || BuildConfig.DEBUG);
        visible(R.id.demo_reset_button, prefs.isDemoMode());
        String version = getString(R.string.settings_version, BuildConfig.VERSION_NAME);
        ((TextView) requireView().findViewById(R.id.version_text)).setText(prefs.isDemoMode()
                ? version + "\n" + getString(R.string.settings_demo_on) : version);
    }

    private void setFallDetection(boolean enabled) {
        if (enabled && !FallDetectionService.isSupported(requireContext())) {
            Messages.show(requireView(), R.string.settings_fall_no_sensor);
            bind();
            return;
        }
        prefs.setFallDetectionEnabled(enabled);
        if (enabled) {
            FallDetectionService.start(requireContext());
            if (!Permissions.hasBackgroundLocation(requireContext())) {
                Messages.show(requireView(), R.string.settings_fall_needs_location);
            }
        } else {
            FallDetectionService.stop(requireContext());
        }
        bind();
    }

    private void setBatteryAlert(boolean enabled) {
        prefs.setBatteryAlertEnabled(enabled);
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> ReminderManager.scheduleBatteryCheck(context));
        bind();
    }

    private void changeLanguage(String language) {
        if (language.equals(prefs.getLanguage())) {
            return;
        }
        prefs.setLanguage(language);
        new NotificationHelper(requireContext()).createChannels();
        AppEvents.notifyChanged(requireContext());
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
    }

    private String lastBackup() {
        long time = prefs.getLastBackupAt();
        if (time == 0) {
            return getString(R.string.settings_never);
        }
        return DateUtils.displayDateTime(time,
                getResources().getConfiguration().getLocales().get(0));
    }

    private void openScreen(int screen) {
        startActivity(ScreenActivity.intent(requireContext(), screen));
    }

    private void onClick(@IdRes int id, Runnable action) {
        requireView().findViewById(id).setOnClickListener(view -> action.run());
    }

    private void row(@IdRes int id, @StringRes int title, String value) {
        View row = requireView().findViewById(id);
        ((TextView) row.findViewById(R.id.row_title)).setText(title);
        ((TextView) row.findViewById(R.id.row_value)).setText(value);
    }

    private void toggle(@IdRes int id, boolean checked, ToggleAction action) {
        CompoundButton toggle = requireView().findViewById(id);
        toggle.setOnCheckedChangeListener(null);
        toggle.setChecked(checked);
        toggle.setOnCheckedChangeListener((button, value) -> action.set(value));
    }

    private void visible(@IdRes int id, boolean visible) {
        requireView().findViewById(id).setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void choose(String request, @StringRes int title, String[] options, int checked) {
        ChoiceDialogFragment.show(getParentFragmentManager(), request, getString(title),
                options, checked);
    }

    private void listen(String request, ChoiceAction action) {
        getParentFragmentManager().setFragmentResultListener(request, getViewLifecycleOwner(),
                (key, result) ->
                        action.choose(result.getInt(ChoiceDialogFragment.RESULT_INDEX)));
    }

    private String[] names(int[] resources) {
        String[] names = new String[resources.length];
        for (int i = 0; i < resources.length; i++) {
            names[i] = getString(resources[i]);
        }
        return names;
    }

    private String[] thresholdNames() {
        String[] names = new String[THRESHOLDS.length];
        for (int i = 0; i < THRESHOLDS.length; i++) {
            names[i] = getString(R.string.percent_value, THRESHOLDS[i]);
        }
        return names;
    }

    private int thresholdIndex() {
        for (int i = 0; i < THRESHOLDS.length; i++) {
            if (THRESHOLDS[i] == prefs.getBatteryThreshold()) {
                return i;
            }
        }
        return -1;
    }

    private String[] languageNames() {
        return new String[]{getString(R.string.language_english),
                getString(R.string.language_arabic)};
    }

    private int languageIndex() {
        return Prefs.LANGUAGE_ARABIC.equals(prefs.getLanguage()) ? 1 : 0;
    }

    private interface ToggleAction {
        void set(boolean enabled);
    }

    private interface ChoiceAction {
        void choose(int index);
    }
}
