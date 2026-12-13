package com.tamam.app.ui;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.tamam.app.R;
import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.IntentHelper;
import com.tamam.app.util.Permissions;
import com.tamam.app.util.Prefs;

public class PermissionsFragment extends Fragment {

    private enum Item {
        NOTIFICATIONS(R.string.permission_notifications_title,
                R.string.permission_notifications_text),
        SMS(R.string.permission_sms_title, R.string.permission_sms_text),
        CALL(R.string.permission_call_title, R.string.permission_call_text),
        LOCATION(R.string.permission_location_title, R.string.permission_location_text),
        BACKGROUND_LOCATION(R.string.permission_background_title,
                R.string.permission_background_text),
        EXACT_ALARMS(R.string.permission_exact_title, R.string.permission_exact_text),
        FULL_SCREEN(R.string.permission_full_screen_title,
                R.string.permission_full_screen_text),
        BATTERY(R.string.permission_battery_title, R.string.permission_battery_text);

        @StringRes
        private final int title;
        @StringRes
        private final int description;

        Item(int title, int description) {
            this.title = title;
            this.description = description;
        }
    }

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                        boolean granted = results.containsValue(true);
                        for (String permission : results.keySet()) {
                            if (!granted && !shouldShowRequestPermissionRationale(permission)) {
                                openAppSettings();
                                break;
                            }
                        }
                        refresh();
                    });

    public PermissionsFragment() {
        super(R.layout.fragment_permissions);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> ReminderManager.rescheduleAll(context));
    }

    private void refresh() {
        ViewGroup list = requireView().findViewById(R.id.permission_list);
        list.removeAllViews();
        LayoutInflater inflater = getLayoutInflater();
        for (Item item : Item.values()) {
            if (!applies(item)) {
                continue;
            }
            View card = inflater.inflate(R.layout.item_permission, list, false);
            ((TextView) card.findViewById(R.id.title_text)).setText(item.title);
            ((TextView) card.findViewById(R.id.description_text)).setText(item.description);
            boolean allowed = isAllowed(item);
            TextView state = card.findViewById(R.id.state_text);
            state.setText(allowed ? R.string.permission_allowed
                    : R.string.permission_not_allowed);
            state.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    allowed ? R.drawable.ic_check : R.drawable.ic_warning, 0, 0, 0);
            TextView button = card.findViewById(R.id.allow_button);
            button.setText(item == Item.BATTERY ? R.string.permission_open_settings
                    : R.string.permission_allow);
            button.setContentDescription(button.getText() + " " + getString(item.title));
            button.setVisibility(allowed && item != Item.BATTERY ? View.GONE : View.VISIBLE);
            button.setOnClickListener(pressed -> request(item));
            list.addView(card);
        }
    }

    private boolean applies(Item item) {
        switch (item) {
            case BACKGROUND_LOCATION:
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                        && new Prefs(requireContext()).isFallDetectionEnabled();
            case EXACT_ALARMS:
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
            case FULL_SCREEN:
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE;
            default:
                return true;
        }
    }

    private boolean isAllowed(Item item) {
        Context context = requireContext();
        switch (item) {
            case NOTIFICATIONS:
                return Permissions.canShowNotifications(context);
            case SMS:
                return Permissions.canSendSms(context);
            case CALL:
                return Permissions.isGranted(context, Manifest.permission.CALL_PHONE);
            case LOCATION:
                return Permissions.hasLocation(context);
            case BACKGROUND_LOCATION:
                return Permissions.hasBackgroundLocation(context);
            case EXACT_ALARMS:
                return Permissions.canScheduleExactAlarms(context);
            case FULL_SCREEN:
                return Permissions.canUseFullScreen(context);
            default:
                return Permissions.ignoresBatteryOptimizations(context);
        }
    }

    @SuppressLint("InlinedApi")
    private void request(Item item) {
        Uri app = Uri.fromParts("package", requireContext().getPackageName(), null);
        FamilySession.expectResult();
        switch (item) {
            case NOTIFICATIONS:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ask(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    openAppSettings();
                }
                break;
            case SMS:
                ask(Manifest.permission.SEND_SMS);
                break;
            case CALL:
                ask(Manifest.permission.CALL_PHONE);
                break;
            case LOCATION:
                ask(Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION);
                break;
            case BACKGROUND_LOCATION:
                if (Permissions.hasLocation(requireContext())) {
                    ask(Manifest.permission.ACCESS_BACKGROUND_LOCATION);
                } else {
                    ask(Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION);
                }
                break;
            case EXACT_ALARMS:
                open(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, app));
                break;
            case FULL_SCREEN:
                open(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, app));
                break;
            default:
                open(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                break;
        }
    }

    private void ask(String... permissions) {
        permissionLauncher.launch(permissions);
    }

    private void open(Intent intent) {
        IntentHelper.openSettings(requireContext(), intent);
    }

    private void openAppSettings() {
        FamilySession.expectResult();
        IntentHelper.openAppSettings(requireContext());
    }
}
