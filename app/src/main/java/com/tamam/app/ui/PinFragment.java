package com.tamam.app.ui;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputLayout;
import com.tamam.app.R;
import com.tamam.app.ui.common.Forms;
import com.tamam.app.util.PinManager;
import com.tamam.app.util.Prefs;
import com.tamam.app.util.Validators;

public class PinFragment extends Fragment implements SetupStep {

    static final String RESULT_ACCEPTED = "pin_accepted";

    private static final String ARGUMENT_CREATE = "create";
    private static final String ARGUMENT_BUTTON = "button";

    private PinManager pins;
    private CountDownTimer lockTimer;
    private TextInputLayout pinLayout;
    private TextInputLayout repeatLayout;
    private EditText pinInput;
    private EditText repeatInput;
    private Button button;

    public PinFragment() {
        super(R.layout.fragment_pin);
    }

    static PinFragment newInstance(boolean create, boolean showButton) {
        Bundle arguments = new Bundle();
        arguments.putBoolean(ARGUMENT_CREATE, create);
        arguments.putBoolean(ARGUMENT_BUTTON, showButton);
        PinFragment fragment = new PinFragment();
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        pins = new PinManager(new Prefs(requireContext()));
        pinLayout = view.findViewById(R.id.pin_layout);
        repeatLayout = view.findViewById(R.id.repeat_layout);
        pinInput = view.findViewById(R.id.pin_input);
        repeatInput = view.findViewById(R.id.repeat_input);
        button = view.findViewById(R.id.pin_button);
        boolean create = isCreate();
        boolean standalone = requireArguments().getBoolean(ARGUMENT_BUTTON);
        pinLayout.setHint(create ? R.string.pin_new : R.string.pin_enter);
        repeatLayout.setVisibility(create ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.pin_warning).setVisibility(create ? View.VISIBLE : View.GONE);
        button.setVisibility(standalone ? View.VISIBLE : View.GONE);
        button.setOnClickListener(pressed -> {
            if (submit()) {
                getParentFragmentManager().setFragmentResult(RESULT_ACCEPTED, new Bundle());
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (!isCreate() && pins.lockedMillisLeft(System.currentTimeMillis()) > 0) {
            showLock();
        }
    }

    @Override
    public void onPause() {
        if (lockTimer != null) {
            lockTimer.cancel();
        }
        super.onPause();
    }

    @Override
    public void onNext(Runnable proceed) {
        if (submit()) {
            proceed.run();
        }
    }

    private boolean submit() {
        String pin = Forms.text(pinInput);
        pinLayout.setError(null);
        repeatLayout.setError(null);
        if (!Validators.isValidPin(pin)) {
            pinLayout.setError(getString(R.string.error_pin_format));
            return false;
        }
        if (isCreate()) {
            if (!pin.equals(Forms.text(repeatInput))) {
                repeatLayout.setError(getString(R.string.error_pin_mismatch));
                return false;
            }
            pins.setPin(pin);
            return true;
        }
        PinManager.Result result = pins.check(pin, System.currentTimeMillis());
        if (result == PinManager.Result.CORRECT) {
            return true;
        }
        pinInput.setText("");
        if (result == PinManager.Result.LOCKED) {
            showLock();
        } else {
            pinLayout.setError(getString(R.string.error_pin_wrong));
        }
        return false;
    }

    private void showLock() {
        if (lockTimer != null) {
            lockTimer.cancel();
        }
        button.setEnabled(false);
        lockTimer = new CountDownTimer(pins.lockedMillisLeft(System.currentTimeMillis()), 500) {
            @Override
            public void onTick(long millisLeft) {
                int seconds = (int) (millisLeft / 1_000) + 1;
                pinLayout.setError(getResources().getQuantityString(R.plurals.pin_locked,
                        seconds, seconds));
            }

            @Override
            public void onFinish() {
                pinLayout.setError(null);
                button.setEnabled(true);
            }
        }.start();
    }

    private boolean isCreate() {
        return requireArguments().getBoolean(ARGUMENT_CREATE);
    }
}
