package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.tamam.app.R;
import com.tamam.app.util.PinManager;
import com.tamam.app.util.Prefs;

public class PinActivity extends BaseActivity {

    private static final String EXTRA_CHANGE = "change";
    private static final String EXTRA_AREA = "area";

    public static Intent changeIntent(Context context) {
        return new Intent(context, PinActivity.class).putExtra(EXTRA_CHANGE, true);
    }

    public static Intent intent(Context context, FamilySession.Area area) {
        return new Intent(context, PinActivity.class).putExtra(EXTRA_AREA, area.name());
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_screen);
        boolean change = getIntent().getBooleanExtra(EXTRA_CHANGE, false)
                && FamilySession.isUnlocked(FamilySession.Area.SETTINGS);
        FamilySession.Area area = FamilySession.Area.SETTINGS;
        if (FamilySession.Area.MEDICINES.name().equals(getIntent().getStringExtra(EXTRA_AREA))) {
            area = FamilySession.Area.MEDICINES;
        }
        final FamilySession.Area unlockedArea = area;
        boolean create = change || !new PinManager(new Prefs(this)).hasPin();
        setUpToolbar(create ? R.string.pin_title_create : R.string.pin_title_verify);
        getSupportFragmentManager().setFragmentResultListener(PinFragment.RESULT_ACCEPTED,
                this, (key, result) -> {
                    FamilySession.unlock(unlockedArea);
                    if (change) {
                        Toast.makeText(this, R.string.settings_pin_saved, Toast.LENGTH_SHORT)
                                .show();
                    }
                    setResult(RESULT_OK);
                    finish();
                });
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragment_container, PinFragment.newInstance(create, true))
                    .commit();
        }
    }
}
