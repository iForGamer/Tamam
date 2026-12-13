package com.tamam.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.tamam.app.R;
import com.tamam.app.service.FallDetectionService;
import com.tamam.app.util.Prefs;

public class MainActivity extends BaseActivity {

    private BottomNavigationView navigation;

    private final ActivityResultLauncher<Intent> pinLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    navigation.setSelectedItemId(R.id.nav_settings);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!new Prefs(this).isOnboardingDone()) {
            startActivity(new Intent(this, SetupActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        navigation = findViewById(R.id.bottom_navigation);
        navigation.setOnItemSelectedListener(this::onTabSelected);
        if (savedInstanceState == null) {
            showTab(R.id.nav_home);
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!isFinishing()) {
            FallDetectionService.startIfEnabled(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (navigation != null && navigation.getSelectedItemId() == R.id.nav_settings
                && !FamilySession.isUnlocked(FamilySession.Area.SETTINGS)) {
            navigation.setSelectedItemId(R.id.nav_home);
        }
    }

    public void openMedicines() {
        navigation.setSelectedItemId(R.id.nav_medicines);
    }

    private boolean onTabSelected(MenuItem item) {
        int tab = item.getItemId();
        if (tab == R.id.nav_settings
                && !FamilySession.isUnlocked(FamilySession.Area.SETTINGS)) {
            pinLauncher.launch(PinActivity.intent(this, FamilySession.Area.SETTINGS));
            return false;
        }
        if (tab == R.id.nav_home || tab == R.id.nav_history) {
            FamilySession.lock();
        }
        showTab(tab);
        return true;
    }

    private void showTab(int tab) {
        FragmentManager manager = getSupportFragmentManager();
        String tag = String.valueOf(tab);
        FragmentTransaction transaction = manager.beginTransaction().setReorderingAllowed(true);
        for (Fragment fragment : manager.getFragments()) {
            if (fragment.getId() == R.id.fragment_container && !tag.equals(fragment.getTag())) {
                transaction.hide(fragment)
                        .setMaxLifecycle(fragment, Lifecycle.State.STARTED);
            }
        }
        Fragment target = manager.findFragmentByTag(tag);
        if (target == null) {
            target = createTab(tab);
            transaction.add(R.id.fragment_container, target, tag);
        } else {
            transaction.show(target);
        }
        transaction.setMaxLifecycle(target, Lifecycle.State.RESUMED).commit();
    }

    private Fragment createTab(int tab) {
        if (tab == R.id.nav_medicines) {
            return new MedicinesFragment();
        }
        if (tab == R.id.nav_history) {
            return new HistoryFragment();
        }
        if (tab == R.id.nav_settings) {
            return new SettingsFragment();
        }
        return new HomeFragment();
    }
}
