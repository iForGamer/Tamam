package com.tamam.app.ui;

import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.lifecycle.ViewModelProvider;

import com.tamam.app.R;
import com.tamam.app.backup.BackupData;
import com.tamam.app.backup.BackupManager;
import com.tamam.app.ui.common.ConfirmDialogFragment;
import com.tamam.app.ui.common.Messages;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.IntentHelper;
import com.tamam.app.util.Prefs;

public class BackupActivity extends BaseActivity {

    private static final String EXTRA_RESTORE_ONLY = "restore_only";
    private static final String REQUEST_RESTORE = "restore_backup";

    private BackupViewModel viewModel;

    private final ActivityResultLauncher<String> createLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(BackupManager.MIME_TYPE), target -> {
                if (target != null) {
                    viewModel.save(target);
                }
            });

    private final ActivityResultLauncher<String[]> openLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), source -> {
                if (source != null) {
                    viewModel.open(source);
                }
            });

    public static Intent restoreIntent(Context context) {
        return new Intent(context, BackupActivity.class).putExtra(EXTRA_RESTORE_ONLY, true);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_backup);
        setUpToolbar(R.string.backup_title);
        viewModel = new ViewModelProvider(this).get(BackupViewModel.class);
        View save = findViewById(R.id.save_file_button);
        View share = findViewById(R.id.share_button);
        View restore = findViewById(R.id.restore_button);
        if (isRestoreOnly()) {
            save.setVisibility(View.GONE);
            share.setVisibility(View.GONE);
            findViewById(R.id.last_backup_text).setVisibility(View.GONE);
        }
        save.setOnClickListener(view -> launch(() ->
                createLauncher.launch(BackupManager.suggestedFileName())));
        share.setOnClickListener(view -> viewModel.share());
        restore.setOnClickListener(view -> launch(() -> openLauncher.launch(
                new String[]{BackupManager.MIME_TYPE, "*/*"})));
        viewModel.getBusy().observe(this, busy -> {
            findViewById(R.id.progress)
                    .setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
            save.setEnabled(!busy);
            share.setEnabled(!busy);
            restore.setEnabled(!busy);
            showLastBackup();
        });
        viewModel.getMessage().observe(this, message -> {
            if (message != null) {
                Messages.show(restore, message);
                viewModel.messageShown();
            }
        });
        viewModel.getReadyToShare().observe(this, file -> {
            if (file != null) {
                shareFile(file);
                viewModel.shared();
            }
        });
        viewModel.getReadyToRestore().observe(this, data -> {
            if (data != null) {
                askToRestore(data);
                viewModel.restoreQuestionShown();
            }
        });
        viewModel.getRestored().observe(this, done -> finishRestore());
        getSupportFragmentManager().setFragmentResultListener(REQUEST_RESTORE, this,
                (key, result) -> viewModel.restore());
    }

    @Override
    protected boolean isFamilyScreen() {
        return !isRestoreOnly();
    }

    private boolean isRestoreOnly() {
        return getIntent().getBooleanExtra(EXTRA_RESTORE_ONLY, false);
    }

    private void launch(Runnable picker) {
        FamilySession.expectResult();
        try {
            picker.run();
        } catch (ActivityNotFoundException e) {
            Messages.show(findViewById(R.id.restore_button), R.string.error_no_app_for_action);
        }
    }

    private void showLastBackup() {
        long time = new Prefs(this).getLastBackupAt();
        ((TextView) findViewById(R.id.last_backup_text)).setText(getString(R.string.backup_last,
                time == 0 ? getString(R.string.settings_never)
                        : DateUtils.displayDateTime(time,
                        getResources().getConfiguration().getLocales().get(0))));
    }

    private void shareFile(Uri file) {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType(BackupManager.MIME_TYPE)
                .putExtra(Intent.EXTRA_STREAM, file)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        send.setClipData(ClipData.newRawUri(null, file));
        FamilySession.expectResult();
        IntentHelper.safeStart(this, send);
    }

    private void askToRestore(BackupData data) {
        int contacts = data.getContacts().size();
        int medicines = data.getMedicines().size();
        int days = data.countHistoryDays();
        String message = getString(R.string.restore_message,
                getResources().getQuantityString(R.plurals.contacts_count, contacts, contacts),
                getResources().getQuantityString(R.plurals.medicines_count, medicines,
                        medicines),
                getResources().getQuantityString(R.plurals.days_count, days, days));
        ConfirmDialogFragment.show(getSupportFragmentManager(), REQUEST_RESTORE,
                getString(R.string.restore_title), message, R.string.restore_confirm, 0);
    }

    private void finishRestore() {
        Toast.makeText(this, R.string.restore_done, Toast.LENGTH_LONG).show();
        String language = new Prefs(this).getLanguage();
        setResult(RESULT_OK);
        if (!isRestoreOnly()) {
            startActivity(new Intent(this, MainActivity.class).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        }
        finish();
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language));
    }
}
