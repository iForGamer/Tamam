package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;

import com.tamam.app.R;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.service.FallDetectionService;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.PinManager;
import com.tamam.app.util.Prefs;

public class SetupActivity extends BaseActivity {

    private enum Step {
        WELCOME(R.string.setup_welcome_title),
        PROFILE(R.string.setup_profile_title),
        CONTACTS(R.string.setup_contacts_title),
        CHECKIN(R.string.setup_checkin_title),
        MEDICINES(R.string.setup_medicines_title),
        PERMISSIONS(R.string.setup_permissions_title),
        PIN(R.string.pin_title_create),
        FINISH(R.string.setup_finish_title);

        private final int title;

        Step(int title) {
            this.title = title;
        }
    }

    private static final String KEY_STEP = "step";
    private static final String KEY_RESTORED = "restored";

    private Step step = Step.WELCOME;
    private boolean restored;
    private Button nextButton;

    private final ActivityResultLauncher<Intent> restoreLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK
                        || !new Prefs(this).isOnboardingDone()) {
                    return;
                }
                restored = true;
                show(Step.PERMISSIONS);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);
        nextButton = findViewById(R.id.next_button);
        nextButton.setOnClickListener(view -> next());
        findViewById(R.id.back_button).setOnClickListener(view ->
                getOnBackPressedDispatcher().onBackPressed());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (step == Step.WELCOME || restored) {
                    finish();
                } else {
                    show(Step.values()[step.ordinal() - 1]);
                }
            }
        });
        if (savedInstanceState == null) {
            show(Step.WELCOME);
        } else {
            step = Step.values()[savedInstanceState.getInt(KEY_STEP)];
            restored = savedInstanceState.getBoolean(KEY_RESTORED);
            showHeader();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_STEP, step.ordinal());
        outState.putBoolean(KEY_RESTORED, restored);
    }

    void startRestore() {
        restoreLauncher.launch(BackupActivity.restoreIntent(this));
    }

    void onOptionalListChanged(boolean empty) {
        if (step == Step.MEDICINES) {
            nextButton.setText(empty ? R.string.setup_skip : R.string.action_next);
        }
    }

    private void next() {
        Fragment fragment =
                getSupportFragmentManager().findFragmentById(R.id.fragment_container);
        Step current = step;
        Runnable advance = () -> {
            if (step != current) {
                return;
            }
            if (restored) {
                continueAfterRestore();
            } else if (step == Step.FINISH) {
                finishSetup();
            } else {
                show(Step.values()[step.ordinal() + 1]);
            }
        };
        if (fragment instanceof SetupStep) {
            ((SetupStep) fragment).onNext(advance);
        } else {
            advance.run();
        }
    }

    private void continueAfterRestore() {
        if (step == Step.PERMISSIONS && !new PinManager(new Prefs(this)).hasPin()) {
            show(Step.PIN);
        } else {
            openHome();
        }
    }

    private void show(Step next) {
        step = next;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, createFragment(next))
                .commit();
        showHeader();
    }

    private void showHeader() {
        TextView stepText = findViewById(R.id.step_text);
        stepText.setText(getString(R.string.setup_step, step.ordinal() + 1,
                Step.values().length));
        stepText.setVisibility(restored ? View.GONE : View.VISIBLE);
        ((TextView) findViewById(R.id.title_text)).setText(step.title);
        findViewById(R.id.back_button).setVisibility(
                step == Step.WELCOME || restored ? View.GONE : View.VISIBLE);
        if (step == Step.WELCOME) {
            nextButton.setText(R.string.setup_start);
        } else if (step == Step.FINISH || restored && step == Step.PIN) {
            nextButton.setText(R.string.setup_finish);
        } else {
            nextButton.setText(R.string.action_next);
        }
        nextButton.setEnabled(true);
    }

    private Fragment createFragment(Step next) {
        switch (next) {
            case PROFILE:
                return new SetupProfileFragment();
            case CONTACTS:
                return new ContactsFragment();
            case CHECKIN:
                return new CheckinTimeFragment();
            case MEDICINES:
                return new MedicinesFragment();
            case PERMISSIONS:
                return new PermissionsFragment();
            case PIN:
                return PinFragment.newInstance(true, false);
            case FINISH:
                return new SetupFinishFragment();
            default:
                return new SetupWelcomeFragment();
        }
    }

    private void finishSetup() {
        nextButton.setEnabled(false);
        Context context = getApplicationContext();
        AppExecutors.disk(() -> {
            new CheckinManager(context).startMonitoring();
            AppExecutors.main(this::openHome);
        });
    }

    private void openHome() {
        FallDetectionService.startIfEnabled(this);
        startActivity(new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        finish();
    }
}
