package com.tamam.app.ui;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.tamam.app.R;

public class SetupWelcomeFragment extends Fragment {

    public SetupWelcomeFragment() {
        super(R.layout.fragment_setup_welcome);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        view.findViewById(R.id.restore_button).setOnClickListener(button ->
                ((SetupActivity) requireActivity()).startRestore());
    }
}
