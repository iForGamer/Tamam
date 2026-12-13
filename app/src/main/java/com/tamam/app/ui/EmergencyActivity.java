package com.tamam.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.tamam.app.R;
import com.tamam.app.comms.CallHelper;
import com.tamam.app.util.IntentHelper;

public class EmergencyActivity extends BaseActivity {

    private EmergencyViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_emergency);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        viewModel = new ViewModelProvider(this).get(EmergencyViewModel.class);
        if (savedInstanceState != null && !viewModel.isStarted()) {
            finish();
            return;
        }
        findViewById(R.id.cancel_button).setOnClickListener(view -> {
            viewModel.cancel();
            finish();
        });
        findViewById(R.id.close_button).setOnClickListener(view -> finish());
        viewModel.getState().observe(this, this::render);
        viewModel.start();
    }

    private void render(EmergencyViewModel.State state) {
        TextView message = findViewById(R.id.message_text);
        Button cancel = findViewById(R.id.cancel_button);
        Button call = findViewById(R.id.call_button);
        View close = findViewById(R.id.close_button);
        boolean counting = state.phase == EmergencyViewModel.Phase.COUNTING;
        boolean finished = state.phase != EmergencyViewModel.Phase.COUNTING
                && state.phase != EmergencyViewModel.Phase.SENDING;
        cancel.setVisibility(counting ? View.VISIBLE : View.GONE);
        close.setVisibility(finished ? View.VISIBLE : View.GONE);
        call.setVisibility(finished && state.number != null ? View.VISIBLE : View.GONE);
        if (state.number != null) {
            call.setText(getString(R.string.emergency_call, state.name));
            call.setOnClickListener(view -> CallHelper.call(this, state.number));
        }
        switch (state.phase) {
            case COUNTING:
                message.setText(getResources().getQuantityString(R.plurals.emergency_counting,
                        state.secondsLeft, state.name, state.secondsLeft));
                break;
            case SENDING:
                message.setText(R.string.emergency_sending);
                break;
            case SENT:
                message.setText(R.string.emergency_sent);
                if (viewModel.takeAction()) {
                    CallHelper.call(this, state.number);
                }
                break;
            case USE_SMS_APP:
                message.setText(R.string.emergency_sms_app);
                if (viewModel.takeAction()) {
                    openSmsApp(state);
                }
                break;
            case COOLDOWN:
                message.setText(R.string.emergency_cooldown);
                break;
            default:
                message.setText(R.string.emergency_no_contacts);
                break;
        }
    }

    private void openSmsApp(EmergencyViewModel.State state) {
        Intent intent = new Intent(Intent.ACTION_SENDTO,
                Uri.parse("smsto:" + Uri.encode(state.recipients, ";+")))
                .putExtra("sms_body", state.message);
        IntentHelper.safeStart(this, intent);
    }
}
