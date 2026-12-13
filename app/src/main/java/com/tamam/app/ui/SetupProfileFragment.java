package com.tamam.app.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputLayout;
import com.tamam.app.R;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.ui.common.Forms;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.Validators;

public class SetupProfileFragment extends Fragment implements SetupStep {

    private EditText nameInput;
    private EditText phoneInput;
    private EditText notesInput;

    public SetupProfileFragment() {
        super(R.layout.fragment_setup_profile);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        nameInput = view.findViewById(R.id.name_input);
        phoneInput = view.findViewById(R.id.phone_input);
        notesInput = view.findViewById(R.id.notes_input);
        if (savedInstanceState == null) {
            Context context = requireContext().getApplicationContext();
            AppExecutors.disk(() -> {
                SeniorProfile profile = new SeniorProfileDao(DbHelper.get(context)).get();
                AppExecutors.main(() -> {
                    if (profile != null && isAdded()
                            && Forms.text(nameInput).isEmpty()) {
                        nameInput.setText(profile.getFullName());
                        phoneInput.setText(profile.getPhone());
                        notesInput.setText(profile.getEmergencyNotes());
                    }
                });
            });
        }
    }

    @Override
    public void onNext(Runnable proceed) {
        TextInputLayout nameLayout = requireView().findViewById(R.id.name_layout);
        TextInputLayout phoneLayout = requireView().findViewById(R.id.phone_layout);
        String name = Forms.text(nameInput);
        String phone = Forms.text(phoneInput);
        boolean nameValid = Validators.isValidName(name);
        boolean phoneValid = phone.isEmpty() || Validators.isValidPhone(phone);
        nameLayout.setError(nameValid ? null : getString(R.string.error_name_required));
        phoneLayout.setError(phoneValid ? null : getString(R.string.error_phone_invalid));
        if (!nameValid || !phoneValid) {
            return;
        }
        SeniorProfile profile = new SeniorProfile(name,
                phone.isEmpty() ? null : Validators.normalizePhone(phone),
                Forms.textOrNull(notesInput));
        Context context = requireContext().getApplicationContext();
        AppExecutors.disk(() -> {
            new SeniorProfileDao(DbHelper.get(context)).save(profile);
            AppExecutors.main(proceed);
        });
    }
}
