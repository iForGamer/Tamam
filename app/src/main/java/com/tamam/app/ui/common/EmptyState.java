package com.tamam.app.ui.common;

import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.tamam.app.R;

public final class EmptyState {

    private EmptyState() {
    }

    public static void bind(View emptyState, @DrawableRes int icon, @StringRes int title) {
        ((ImageView) emptyState.findViewById(R.id.empty_icon)).setImageResource(icon);
        ((TextView) emptyState.findViewById(R.id.empty_title)).setText(title);
    }

    public static void addAction(View emptyState, @StringRes int label, Runnable action) {
        Button button = emptyState.findViewById(R.id.empty_action);
        button.setText(label);
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(view -> action.run());
    }

    public static void bind(View emptyState, @DrawableRes int icon, @StringRes int title,
                            @StringRes int message) {
        bind(emptyState, icon, title);
        TextView messageText = emptyState.findViewById(R.id.empty_message);
        messageText.setText(message);
        messageText.setVisibility(View.VISIBLE);
    }
}
