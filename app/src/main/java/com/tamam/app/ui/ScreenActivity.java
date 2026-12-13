package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.tamam.app.R;

public class ScreenActivity extends BaseActivity {

    public static final int SCREEN_CONTACTS = 1;
    public static final int SCREEN_CHECKIN_TIME = 2;
    public static final int SCREEN_PERMISSIONS = 3;

    private static final String EXTRA_SCREEN = "screen";

    public static Intent intent(Context context, int screen) {
        return new Intent(context, ScreenActivity.class).putExtra(EXTRA_SCREEN, screen);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_screen);
        int screen = screen();
        Fragment fragment;
        if (screen == SCREEN_CONTACTS) {
            setUpToolbar(R.string.contacts_title);
            fragment = new ContactsFragment();
        } else if (screen == SCREEN_CHECKIN_TIME) {
            setUpToolbar(R.string.settings_checkin);
            fragment = CheckinTimeFragment.withSaveButton();
        } else {
            setUpToolbar(R.string.permissions_title);
            fragment = new PermissionsFragment();
        }
        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .add(R.id.fragment_container, fragment)
                    .commit();
        }
    }

    @Override
    protected boolean isFamilyScreen() {
        return screen() != SCREEN_PERMISSIONS;
    }

    private int screen() {
        return getIntent().getIntExtra(EXTRA_SCREEN, SCREEN_PERMISSIONS);
    }
}
