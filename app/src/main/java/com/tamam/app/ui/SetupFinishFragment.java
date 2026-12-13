package com.tamam.app.ui;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.tamam.app.R;
import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Permissions;
import com.tamam.app.util.Prefs;

public class SetupFinishFragment extends Fragment {

    private static final String KEY_TEST_ID = "test_id";

    private long testAlertId = -1;

    private final BroadcastReceiver dataChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            showTestResult();
        }
    };

    public SetupFinishFragment() {
        super(R.layout.fragment_setup_finish);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            testAlertId = savedInstanceState.getLong(KEY_TEST_ID, -1);
        }
        view.findViewById(R.id.test_button).setOnClickListener(button -> sendTest());
        showSummary();
    }

    @Override
    public void onResume() {
        super.onResume();
        AppEvents.register(requireContext(), dataChanged);
        showTestResult();
    }

    @Override
    public void onPause() {
        requireContext().unregisterReceiver(dataChanged);
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(KEY_TEST_ID, testAlertId);
    }

    private void showSummary() {
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> {
            DbHelper helper = DbHelper.get(context);
            SeniorProfile profile = new SeniorProfileDao(helper).get();
            int contacts = new ContactDao(helper).count();
            int medicines = new MedicineDao(helper).getActive().size();
            Prefs prefs = new Prefs(context);
            AppExecutors.main(() -> {
                if (isAdded() && profile != null) {
                    ((TextView) requireView().findViewById(R.id.summary_text)).setText(
                            getString(R.string.setup_summary, profile.getFullName(), contacts,
                                    DateUtils.displayTime(prefs.getCheckinTime()),
                                    prefs.getDeadlineMinutes(), medicines));
                }
            });
        });
    }

    private void sendTest() {
        if (!Permissions.canSendSms(requireContext())) {
            showStatus(R.string.setup_test_no_permission);
            return;
        }
        showStatus(R.string.setup_test_sending);
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> {
            long id = SmsHelper.sendAlert(context, AlertType.TEST,
                    new AlertMessages(context).test(),
                    new ContactDao(DbHelper.get(context)).getAlertRecipients(), null);
            AppExecutors.main(() -> {
                testAlertId = id;
                showTestResult();
            });
        });
    }

    private void showTestResult() {
        if (testAlertId == -1 || !isAdded()) {
            return;
        }
        Context context = requireContext().getApplicationContext();
        long id = testAlertId;
        AppExecutors.disk(() -> {
            AlertLog alert = new AlertDao(DbHelper.get(context)).getById(id);
            AppExecutors.main(() -> {
                if (alert == null || !isAdded()) {
                    return;
                }
                if (alert.getOutcome() == AlertOutcome.SENT) {
                    showStatus(R.string.setup_test_sent);
                } else if (alert.getOutcome() == AlertOutcome.FAILED) {
                    showStatus(R.string.setup_test_failed);
                } else {
                    showStatus(R.string.setup_test_sending);
                }
            });
        });
    }

    private void showStatus(int message) {
        if (getView() != null) {
            ((TextView) getView().findViewById(R.id.test_status_text)).setText(message);
        }
    }
}
