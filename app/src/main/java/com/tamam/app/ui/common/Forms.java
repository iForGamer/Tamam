package com.tamam.app.ui.common;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.TextView;

public final class Forms {

    private Forms() {
    }

    public static String text(TextView input) {
        return input.getText() == null ? "" : input.getText().toString().trim();
    }

    public static String textOrNull(TextView input) {
        String value = text(input);
        return value.isEmpty() ? null : value;
    }

    public static void onChange(TextView input, Runnable action) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                action.run();
            }
        });
    }
}
