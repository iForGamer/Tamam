package com.tamam.app.ui.common;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tamam.app.R;

public class ChoiceDialogFragment extends DialogFragment {

    public static final String RESULT_INDEX = "index";

    private static final String KEY_REQUEST = "request";
    private static final String KEY_TITLE = "title";
    private static final String KEY_OPTIONS = "options";
    private static final String KEY_CHECKED = "checked";

    public static void show(FragmentManager manager, String requestKey, String title,
                            String[] options, int checked) {
        Bundle arguments = new Bundle();
        arguments.putString(KEY_REQUEST, requestKey);
        arguments.putString(KEY_TITLE, title);
        arguments.putStringArray(KEY_OPTIONS, options);
        arguments.putInt(KEY_CHECKED, checked);
        ChoiceDialogFragment dialog = new ChoiceDialogFragment();
        dialog.setArguments(arguments);
        dialog.show(manager, requestKey);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle arguments = requireArguments();
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(arguments.getString(KEY_TITLE))
                .setSingleChoiceItems(arguments.getStringArray(KEY_OPTIONS),
                        arguments.getInt(KEY_CHECKED), (dialog, index) -> {
                            Bundle result = new Bundle();
                            result.putInt(RESULT_INDEX, index);
                            getParentFragmentManager().setFragmentResult(
                                    arguments.getString(KEY_REQUEST), result);
                            dismiss();
                        })
                .setNegativeButton(R.string.action_cancel, null)
                .create();
    }
}
