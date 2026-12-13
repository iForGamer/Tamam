package com.tamam.app.ui;

import android.app.Application;
import android.location.Location;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.comms.AlertMessages;
import com.tamam.app.comms.LocationHelper;
import com.tamam.app.comms.SmsHelper;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Contact;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Permissions;

import java.util.ArrayList;
import java.util.List;

public class EmergencyViewModel extends AndroidViewModel {

    enum Phase {
        COUNTING,
        SENDING,
        SENT,
        USE_SMS_APP,
        COOLDOWN,
        NO_CONTACTS
    }

    static class State {
        final Phase phase;
        int secondsLeft;
        String name;
        String number;
        String recipients;
        String message;

        State(Phase phase) {
            this.phase = phase;
        }
    }

    private static final long COUNTDOWN = 5_000L;
    private static final long LOCATION_LIMIT = 3_000L;
    private static final long COOLDOWN = 30_000L;

    private final MutableLiveData<State> state = new MutableLiveData<>();
    private CountDownTimer timer;
    private Contact primary;
    private boolean started;
    private boolean cancelled;
    private boolean actionTaken;

    public EmergencyViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<State> getState() {
        return state;
    }

    void start() {
        if (started) {
            return;
        }
        started = true;
        AppExecutors.disk(() -> {
            DbHelper helper = DbHelper.get(getApplication());
            Contact contact = new ContactDao(helper).getPrimary();
            AlertLog last = new AlertDao(helper).getLatest(AlertType.EMERGENCY);
            boolean tooSoon = last != null
                    && System.currentTimeMillis() - last.getCreatedAt() < COOLDOWN;
            AppExecutors.main(() -> {
                primary = contact;
                if (primary == null) {
                    state.setValue(state(Phase.NO_CONTACTS));
                } else if (tooSoon) {
                    state.setValue(state(Phase.COOLDOWN));
                } else {
                    countDown();
                }
            });
        });
    }

    void cancel() {
        cancelled = true;
        if (timer != null) {
            timer.cancel();
        }
    }

    boolean isStarted() {
        return started;
    }

    boolean takeAction() {
        if (actionTaken) {
            return false;
        }
        actionTaken = true;
        return true;
    }

    @Override
    protected void onCleared() {
        cancel();
    }

    private void countDown() {
        if (cancelled) {
            return;
        }
        timer = new CountDownTimer(COUNTDOWN, 200) {
            @Override
            public void onTick(long millisLeft) {
                State counting = state(Phase.COUNTING);
                counting.secondsLeft = (int) Math.ceil(millisLeft / 1000.0);
                state.setValue(counting);
            }

            @Override
            public void onFinish() {
                state.setValue(state(Phase.SENDING));
                LocationHelper.getLocation(getApplication(), LOCATION_LIMIT,
                        location -> AppExecutors.disk(() -> send(location)));
            }
        }.start();
    }

    private void send(@Nullable Location location) {
        DbHelper helper = DbHelper.get(getApplication());
        List<Contact> recipients = new ContactDao(helper).getAlertRecipients();
        String message = new AlertMessages(getApplication())
                .emergency(System.currentTimeMillis(), location);
        boolean automatic = Permissions.canSendSms(getApplication());
        if (automatic) {
            SmsHelper.sendAlert(getApplication(), AlertType.EMERGENCY, message, recipients,
                    location);
        } else {
            long id = SmsHelper.createAlert(getApplication(), AlertType.EMERGENCY,
                    DateUtils.today(), message, recipients, location);
            new AlertDao(helper).updateOutcome(id, AlertOutcome.FAILED);
        }
        State result = state(automatic ? Phase.SENT : Phase.USE_SMS_APP);
        List<String> numbers = new ArrayList<>();
        for (Contact contact : recipients) {
            numbers.add(contact.getPhone());
        }
        result.recipients = String.join(";", numbers);
        result.message = message;
        state.postValue(result);
    }

    private State state(Phase phase) {
        State value = new State(phase);
        if (primary != null) {
            value.name = primary.getName();
            value.number = primary.getPhone();
        }
        return value;
    }
}
