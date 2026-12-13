package com.tamam.app.ui;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.tamam.app.R;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.ui.common.ConfirmDialogFragment;
import com.tamam.app.ui.common.EmptyState;
import com.tamam.app.util.AppEvents;
import com.tamam.app.util.Prefs;

public class MedicinesFragment extends Fragment implements MedicineAdapter.Listener {

    private static final String REQUEST_DELETE = "delete_medicine";
    private static final String KEY_ACTION = "pending_action";
    private static final String KEY_ID = "pending_id";
    private static final String KEY_NAME = "pending_name";
    private static final int ACTION_NONE = 0;
    private static final int ACTION_ADD = 1;
    private static final int ACTION_EDIT = 2;
    private static final int ACTION_DELETE = 3;

    private MedicinesViewModel viewModel;
    private int pendingAction = ACTION_NONE;
    private long pendingId;
    private String pendingName;

    // Refreshes the list when a dose changes (for example "Taken" tapped in a notification).
    private final BroadcastReceiver dataChanged = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            viewModel.load();
        }
    };

    private final ActivityResultLauncher<Intent> pinLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    runPendingAction();
                }
                pendingAction = ACTION_NONE;
            });

    public MedicinesFragment() {
        super(R.layout.fragment_medicines);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            pendingAction = savedInstanceState.getInt(KEY_ACTION);
            pendingId = savedInstanceState.getLong(KEY_ID);
            pendingName = savedInstanceState.getString(KEY_NAME);
        }
        viewModel = new ViewModelProvider(this).get(MedicinesViewModel.class);
        boolean inSetup = requireActivity() instanceof SetupActivity;
        view.findViewById(R.id.title_text).setVisibility(inSetup ? View.GONE : View.VISIBLE);
        view.findViewById(R.id.hint_text).setVisibility(inSetup ? View.VISIBLE : View.GONE);
        MedicineAdapter adapter = new MedicineAdapter(this);
        RecyclerView list = view.findViewById(R.id.list);
        list.setAdapter(adapter);
        View emptyState = view.findViewById(R.id.empty_state);
        EmptyState.bind(emptyState, R.drawable.ic_medicine, R.string.medicines_empty);
        View addButton = view.findViewById(R.id.add_button);
        addButton.setOnClickListener(button -> askFamily(ACTION_ADD, 0, null));
        EmptyState.addAction(emptyState, R.string.medicines_add,
                () -> askFamily(ACTION_ADD, 0, null));
        viewModel.getRows().observe(getViewLifecycleOwner(), rows -> {
            adapter.setRows(rows);
            emptyState.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            addButton.setVisibility(rows.isEmpty() ? View.GONE : View.VISIBLE);
            if (requireActivity() instanceof SetupActivity) {
                ((SetupActivity) requireActivity()).onOptionalListChanged(rows.isEmpty());
            }
        });
        getParentFragmentManager().setFragmentResultListener(REQUEST_DELETE,
                getViewLifecycleOwner(), (key, result) -> viewModel.delete(
                        result.getLong(ConfirmDialogFragment.RESULT_ITEM_ID)));
    }

    @Override
    public void onResume() {
        super.onResume();
        AppEvents.register(requireContext(), dataChanged);
        viewModel.load();
    }

    @Override
    public void onPause() {
        requireContext().unregisterReceiver(dataChanged);
        super.onPause();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_ACTION, pendingAction);
        outState.putLong(KEY_ID, pendingId);
        outState.putString(KEY_NAME, pendingName);
    }

    @Override
    public void onEdit(Medicine medicine) {
        askFamily(ACTION_EDIT, medicine.getId(), medicine.getName());
    }

    @Override
    public void onTaken(DoseLog dose) {
        viewModel.take(dose.getId());
    }

    @Override
    public void onDelete(Medicine medicine) {
        askFamily(ACTION_DELETE, medicine.getId(), medicine.getName());
    }

    private void askFamily(int action, long id, String name) {
        pendingAction = action;
        pendingId = id;
        pendingName = name;
        if (!new Prefs(requireContext()).isOnboardingDone() || FamilySession.isUnlocked(FamilySession.Area.MEDICINES)) {
            runPendingAction();
        } else {
            pinLauncher.launch(PinActivity.intent(requireContext(),
                    FamilySession.Area.MEDICINES));
        }
    }

    private void runPendingAction() {
        if (pendingAction == ACTION_ADD || pendingAction == ACTION_EDIT) {
            startActivity(MedicineEditActivity.intent(requireContext(), pendingId));
        } else if (pendingAction == ACTION_DELETE) {
            ConfirmDialogFragment.show(getParentFragmentManager(), REQUEST_DELETE,
                    getString(R.string.medicine_delete_title, pendingName),
                    getString(R.string.medicine_delete_message), R.string.action_delete,
                    pendingId);
        }
        pendingAction = ACTION_NONE;
    }
}
