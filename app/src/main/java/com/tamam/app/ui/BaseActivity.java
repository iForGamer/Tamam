package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.graphics.Insets;
import androidx.core.os.LocaleListCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.tamam.app.R;
import com.tamam.app.util.Prefs;

public abstract class BaseActivity extends AppCompatActivity {

    private static final float LARGE_FACTOR = 1.15f;
    private static final float EXTRA_LARGE_FACTOR = 1.3f;
    private static final float LARGEST_SCALE = 2f;
    private static final String KEY_ASKING_PIN = "asking_pin";

    private boolean askingPin;

    private final ActivityResultLauncher<Intent> unlockLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                askingPin = false;
                if (result.getResultCode() != RESULT_OK) {
                    finish();
                }
            });

    @Override
    protected void attachBaseContext(Context base) {
        Configuration configuration = new Configuration(base.getResources().getConfiguration());
        float systemScale = configuration.fontScale;
        configuration.fontScale = Math.min(
                systemScale * textFactor(new Prefs(base).getTextScale()),
                Math.max(systemScale, LARGEST_SCALE));
        super.attachBaseContext(base.createConfigurationContext(configuration));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        askingPin = savedInstanceState != null
                && savedInstanceState.getBoolean(KEY_ASKING_PIN);
        SystemBarStyle barStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(this, barStyle, barStyle);
        syncLanguage();
    }

    @Override
    public void setContentView(@LayoutRes int layout) {
        super.setContentView(layout);
        keepContentInsideSystemBars(findViewById(android.R.id.content));
    }

    @Override
    protected void onStart() {
        super.onStart();
        FamilySession.onScreenStarted();
        if (!askingPin && isFamilyScreen() && new Prefs(this).isOnboardingDone()
                && !FamilySession.isUnlocked(familyArea())) {
            askingPin = true;
            unlockLauncher.launch(PinActivity.intent(this, familyArea()));
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_ASKING_PIN, askingPin);
    }

    @Override
    protected void onResume() {
        super.onResume();
        FamilySession.onScreenResumed();
    }

    @Override
    protected void onPause() {
        FamilySession.onScreenPaused();
        super.onPause();
    }

    protected boolean isFamilyScreen() {
        return false;
    }

    // Which PIN area a family screen belongs to. Settings is the default.
    protected FamilySession.Area familyArea() {
        return FamilySession.Area.SETTINGS;
    }

    protected void setUpToolbar(@StringRes int title) {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(title);
        toolbar.setNavigationOnClickListener(view ->
                getOnBackPressedDispatcher().onBackPressed());
    }

    private void keepContentInsideSystemBars(View content) {
        ViewCompat.setOnApplyWindowInsetsListener(content, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void syncLanguage() {
        Prefs prefs = new Prefs(this);
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales.isEmpty()) {
            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(prefs.getLanguage()));
            return;
        }
        String language = locales.get(0).getLanguage();
        if (Prefs.LANGUAGE_ARABIC.equals(language) || Prefs.LANGUAGE_ENGLISH.equals(language)) {
            prefs.setLanguage(language);
        }
    }

    private float textFactor(int textScale) {
        if (textScale == Prefs.TEXT_LARGE) {
            return LARGE_FACTOR;
        }
        if (textScale == Prefs.TEXT_EXTRA_LARGE) {
            return EXTRA_LARGE_FACTOR;
        }
        return 1f;
    }
}
