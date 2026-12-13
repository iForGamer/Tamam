package com.tamam.app.ui;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.widget.Button;
import android.widget.EditText;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputLayout;
import com.tamam.app.R;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.Contact;
import com.tamam.app.ui.common.Forms;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.Validators;

public class ContactEditActivity extends BaseActivity {

    private static final String EXTRA_ID = "contact_id";

    private long contactId;
    private boolean saving;
    private TextInputLayout nameLayout;
    private TextInputLayout phoneLayout;
    private EditText nameInput;
    private EditText phoneInput;
    private EditText relationshipInput;
    private MaterialSwitch primarySwitch;
    private MaterialSwitch alertsSwitch;
    private Button saveButton;

    private final ActivityResultLauncher<Intent> pickLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                Intent data = result.getData();
                if (result.getResultCode() == RESULT_OK && data != null
                        && data.getData() != null) {
                    readPickedContact(data.getData());
                }
            });

    public static Intent intent(Context context, long contactId) {
        return new Intent(context, ContactEditActivity.class).putExtra(EXTRA_ID, contactId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contact_edit);
        contactId = getIntent().getLongExtra(EXTRA_ID, 0);
        setUpToolbar(contactId > 0 ? R.string.contact_form_edit : R.string.contact_form_add);
        nameLayout = findViewById(R.id.name_layout);
        phoneLayout = findViewById(R.id.phone_layout);
        nameInput = findViewById(R.id.name_input);
        phoneInput = findViewById(R.id.phone_input);
        relationshipInput = findViewById(R.id.relationship_input);
        primarySwitch = findViewById(R.id.primary_switch);
        alertsSwitch = findViewById(R.id.alerts_switch);
        saveButton = findViewById(R.id.save_button);
        if (savedInstanceState == null) {
            alertsSwitch.setChecked(true);
        }
        Forms.onChange(nameInput, () -> {
            nameLayout.setError(Validators.isValidName(Forms.text(nameInput)) ? null
                    : getString(R.string.error_name_required));
            validate();
        });
        Forms.onChange(phoneInput, () -> {
            phoneLayout.setError(Validators.isValidPhone(Forms.text(phoneInput)) ? null
                    : getString(R.string.error_phone_invalid));
            validate();
        });
        findViewById(R.id.pick_button).setOnClickListener(view -> pickContact());
        saveButton.setOnClickListener(view -> save());
        loadContact(savedInstanceState == null);
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        validate();
    }

    @Override
    protected boolean isFamilyScreen() {
        return true;
    }

    private void loadContact(boolean fillFields) {
        AppExecutors.disk(() -> {
            ContactDao dao = new ContactDao(DbHelper.get(this));
            Contact stored = contactId > 0 ? dao.getById(contactId) : null;
            boolean mustBePrimary = stored != null ? stored.isPrimary() : dao.count() == 0;
            boolean mustReceive = stored != null ? dao.isOnlyAlertRecipient(contactId)
                    : dao.count() == 0;
            AppExecutors.main(() -> {
                if (isDestroyed()) {
                    return;
                }
                if (stored != null && fillFields) {
                    nameInput.setText(stored.getName());
                    phoneInput.setText(stored.getPhone());
                    relationshipInput.setText(stored.getRelationship());
                    primarySwitch.setChecked(stored.isPrimary());
                    alertsSwitch.setChecked(stored.isReceivesAlerts());
                }
                if (mustBePrimary) {
                    primarySwitch.setChecked(true);
                    primarySwitch.setEnabled(false);
                }
                if (mustReceive) {
                    alertsSwitch.setChecked(true);
                    alertsSwitch.setEnabled(false);
                }
            });
        });
    }

    private void pickContact() {
        Intent pick = new Intent(Intent.ACTION_PICK,
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        if (pick.resolveActivity(getPackageManager()) == null) {
            Messages.show(saveButton, R.string.error_no_app_for_action);
            return;
        }
        FamilySession.expectResult();
        pickLauncher.launch(pick);
    }

    private void readPickedContact(Uri uri) {
        AppExecutors.disk(() -> {
            String[] columns = {ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER};
            try (Cursor cursor = getContentResolver().query(uri, columns, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    String name = cursor.getString(0);
                    String phone = Validators.normalizePhone(cursor.getString(1));
                    AppExecutors.main(() -> {
                        nameInput.setText(name);
                        phoneInput.setText(phone);
                    });
                    return;
                }
            } catch (SecurityException | IllegalArgumentException e) {
                AppExecutors.main(() ->
                        Messages.show(saveButton, R.string.error_contact_pick));
                return;
            }
            AppExecutors.main(() -> Messages.show(saveButton, R.string.error_contact_pick));
        });
    }

    private boolean validate() {
        boolean valid = Validators.isValidName(Forms.text(nameInput))
                && Validators.isValidPhone(Forms.text(phoneInput));
        saveButton.setEnabled(valid && !saving);
        return valid;
    }

    private void save() {
        if (!validate()) {
            return;
        }
        saving = true;
        saveButton.setEnabled(false);
        Contact contact = new Contact(Forms.text(nameInput),
                Validators.normalizePhone(Forms.text(phoneInput)),
                Forms.textOrNull(relationshipInput));
        contact.setId(contactId);
        contact.setPrimary(primarySwitch.isChecked());
        contact.setReceivesAlerts(alertsSwitch.isChecked());
        AppExecutors.disk(() -> {
            ContactDao dao = new ContactDao(DbHelper.get(this));
            boolean saved = contactId > 0 ? dao.update(contact) : dao.insert(contact) != -1;
            AppExecutors.main(() -> {
                if (saved) {
                    finish();
                } else {
                    saving = false;
                    saveButton.setEnabled(true);
                    phoneLayout.setError(getString(R.string.error_phone_duplicate));
                }
            });
        });
    }
}
