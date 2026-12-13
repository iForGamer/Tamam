package com.tamam.app.ui;

import android.app.Application;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.R;
import com.tamam.app.backup.BackupData;
import com.tamam.app.backup.BackupException;
import com.tamam.app.backup.BackupManager;
import com.tamam.app.util.AppExecutors;

import java.io.IOException;

public class BackupViewModel extends AndroidViewModel {

    private static final String TAG = "BackupViewModel";

    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> message = new MutableLiveData<>();
    private final MutableLiveData<BackupData> readyToRestore = new MutableLiveData<>();
    private final MutableLiveData<Uri> readyToShare = new MutableLiveData<>();
    private final MutableLiveData<Boolean> restored = new MutableLiveData<>();
    private BackupData chosen;

    public BackupViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<Boolean> getBusy() {
        return busy;
    }

    LiveData<Integer> getMessage() {
        return message;
    }

    LiveData<BackupData> getReadyToRestore() {
        return readyToRestore;
    }

    LiveData<Uri> getReadyToShare() {
        return readyToShare;
    }

    LiveData<Boolean> getRestored() {
        return restored;
    }

    void messageShown() {
        message.setValue(null);
    }

    void restoreQuestionShown() {
        readyToRestore.setValue(null);
    }

    void shared() {
        readyToShare.setValue(null);
    }

    void save(Uri target) {
        run(R.string.backup_failed, () -> {
            manager().saveTo(target);
            message.postValue(R.string.backup_saved);
        });
    }

    void share() {
        run(R.string.backup_failed, () -> readyToShare.postValue(manager().createShareFile()));
    }

    void open(Uri source) {
        run(R.string.error_backup_unreadable, () -> {
            try {
                chosen = manager().read(source);
                readyToRestore.postValue(chosen);
            } catch (BackupException e) {
                message.postValue(messageFor(e.getProblem()));
            }
        });
    }

    void restore() {
        if (chosen == null) {
            message.setValue(R.string.restore_failed);
            return;
        }
        run(R.string.restore_failed, () -> {
            manager().restore(chosen);
            restored.postValue(true);
        });
    }

    private void run(@StringRes int failure, Task task) {
        busy.setValue(true);
        AppExecutors.disk(() -> {
            try {
                task.run();
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Backup task failed", e);
                message.postValue(failure);
            } finally {
                busy.postValue(false);
            }
        });
    }

    private BackupManager manager() {
        return new BackupManager(getApplication());
    }

    @StringRes
    private int messageFor(BackupException.Problem problem) {
        switch (problem) {
            case EMPTY:
                return R.string.error_backup_empty;
            case NOT_TAMAM:
                return R.string.error_backup_not_tamam;
            case NEWER_VERSION:
                return R.string.error_backup_newer;
            case INVALID_DATA:
                return R.string.error_backup_invalid;
            default:
                return R.string.error_backup_unreadable;
        }
    }

    private interface Task {
        void run() throws IOException;
    }
}
