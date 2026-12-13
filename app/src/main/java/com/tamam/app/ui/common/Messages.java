package com.tamam.app.ui.common;

import android.view.View;

import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.tamam.app.R;

public final class Messages {

    private static final int MAX_LINES = 5;

    private Messages() {
    }

    public static void show(View view, @StringRes int message) {
        Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG)
                .setTextMaxLines(MAX_LINES);
        View bottomBar = view.getRootView().findViewById(R.id.bottom_navigation);
        if (bottomBar == null) {
            bottomBar = view.getRootView().findViewById(R.id.next_button);
        }
        if (bottomBar != null) {
            snackbar.setAnchorView(bottomBar);
        }
        snackbar.show();
    }
}
