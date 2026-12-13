package com.tamam.app.ui.common;

import android.app.Dialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tamam.app.R;

public class ConfirmDialogFragment extends DialogFragment {

    public static final String RESULT_ITEM_ID = "item_id";

    private static final String KEY_REQUEST = "request";
    private static final String KEY_TITLE = "title";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_BUTTON = "button";

    public static void show(FragmentManager manager, String requestKey, String title,
                            String message, @StringRes int button, long itemId) {
        Bundle arguments = new Bundle();
        arguments.putString(KEY_REQUEST, requestKey);
        arguments.putString(KEY_TITLE, title);
        arguments.putString(KEY_MESSAGE, message);
        arguments.putInt(KEY_BUTTON, button);
        arguments.putLong(RESULT_ITEM_ID, itemId);
        ConfirmDialogFragment dialog = new ConfirmDialogFragment();
        dialog.setArguments(arguments);
        dialog.show(manager, requestKey);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Bundle arguments = requireArguments();
        View view = requireActivity().getLayoutInflater().inflate(R.layout.dialog_confirm, null);
        ((TextView) view.findViewById(R.id.title_text)).setText(arguments.getString(KEY_TITLE));
        ((TextView) view.findViewById(R.id.message_text))
                .setText(arguments.getString(KEY_MESSAGE));
        Button confirm = view.findViewById(R.id.confirm_button);
        confirm.setText(arguments.getInt(KEY_BUTTON));
        confirm.setOnClickListener(button -> {
            Bundle result = new Bundle();
            result.putLong(RESULT_ITEM_ID, arguments.getLong(RESULT_ITEM_ID));
            getParentFragmentManager().setFragmentResult(
                    arguments.getString(KEY_REQUEST), result);
            dismiss();
        });
        view.findViewById(R.id.cancel_button).setOnClickListener(button -> dismiss());
        return new MaterialAlertDialogBuilder(requireContext()).setView(view).create();
    }
}
