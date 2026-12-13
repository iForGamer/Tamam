package com.tamam.app;

import static com.tamam.app.AppState.context;
import static com.tamam.app.AppState.onDisk;
import static com.tamam.app.AppState.run;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Permissions;
import com.tamam.app.util.Prefs;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class CheckinFlowTest {

    private final String today = DateUtils.today();

    @Before
    public void prepare() {
        AppState.reset();
        AppState.setUpFamily();
    }

    @After
    public void clean() {
        AppState.reset();
    }

    @Test
    public void passedDeadlineAlertsExactlyOnce() {
        passDeadline();

        run(() -> manager().evaluateToday());
        run(() -> manager().evaluateToday());

        assertEquals(CheckinStatus.MISSED, today().getStatus());
        assertEquals(1, count(AlertType.MISSED_CHECKIN));
        assertTrue(missedAlert().getMessage().contains("Ahmed"));
    }

    @Test
    public void unsentAlertIsNotReportedAsDelivered() {
        if (Permissions.canSendSms(context())) {
            return;
        }
        passDeadline();

        run(() -> manager().evaluateToday());

        assertEquals(AlertOutcome.FAILED, missedAlert().getOutcome());
        assertEquals(0, today().getAlertSentAt());
        assertEquals(CheckinManager.State.FAMILY_UNREACHABLE,
                onDisk(() -> manager().currentState()));
    }

    @Test
    public void secondCheckInChangesNothing() {
        run(() -> new CheckinDao(DbHelper.get(context()))
                .getOrCreate(today, System.currentTimeMillis() + DateUtils.MINUTE));

        assertEquals(CheckinManager.Result.CHECKED_IN, onDisk(() -> manager().checkIn()));
        long first = today().getCheckedInAt();

        assertEquals(CheckinManager.Result.ALREADY_CHECKED_IN,
                onDisk(() -> manager().checkIn()));
        assertEquals(first, today().getCheckedInAt());
    }

    @Test
    public void lateCheckInAfterTheAlertSendsAnUpdate() {
        passDeadline();
        run(() -> manager().evaluateToday());
        AlertLog alert = missedAlert();
        run(() -> manager().onMissedAlertSent(alert));

        CheckinManager.Result result = onDisk(() -> manager().checkIn());

        assertEquals(CheckinManager.Result.CHECKED_IN_LATE, result);
        assertTrue(today().isLate());
        assertTrue(today().getAlertSentAt() > 0);
        assertEquals(1, count(AlertType.CHECKIN_UPDATE));
    }

    @Test
    public void alertDeliveredAfterACheckInStillSendsOneUpdate() {
        passDeadline();
        run(() -> manager().evaluateToday());
        AlertLog alert = missedAlert();
        run(() -> manager().checkIn());
        assertEquals(0, count(AlertType.CHECKIN_UPDATE));

        run(() -> manager().onMissedAlertSent(alert));
        run(() -> manager().onMissedAlertSent(alert));

        assertEquals(1, count(AlertType.CHECKIN_UPDATE));
    }

    @Test
    public void finishingSetupAfterTheDeadlineDoesNotAlertToday() {
        run(() -> {
            Prefs prefs = new Prefs(context());
            prefs.setCheckinTime("00:00");
            prefs.setDeadlineMinutes(0);
            manager().startMonitoring();
            manager().evaluateToday();
        });

        assertEquals(0, count(AlertType.MISSED_CHECKIN));
        assertEquals(DateUtils.plusDays(today, 1),
                new Prefs(context()).getMonitoringStartDay());
    }

    @Test
    public void phoneThatWasOffAlertsOnlyForYesterday() {
        run(() -> {
            new Prefs(context()).setMonitoringStartDay(DateUtils.plusDays(today, -3));
            manager().evaluateToday();
        });

        List<Checkin> past = onDisk(() -> new CheckinDao(DbHelper.get(context())).getRange(
                DateUtils.plusDays(today, -3), DateUtils.plusDays(today, -1)));
        assertEquals(3, past.size());
        for (Checkin checkin : past) {
            assertEquals(CheckinStatus.MISSED, checkin.getStatus());
        }
        assertTrue(onDisk(() -> new AlertDao(DbHelper.get(context()))
                .existsMissedAlert(DateUtils.plusDays(today, -1))));
        assertTrue(count(AlertType.MISSED_CHECKIN) <= 2);
        assertEquals(null, onDisk(() -> new AlertDao(DbHelper.get(context()))
                .getMissedAlert(DateUtils.plusDays(today, -2))));
    }

    private CheckinManager manager() {
        return new CheckinManager(context());
    }

    private void passDeadline() {
        run(() -> new CheckinDao(DbHelper.get(context()))
                .getOrCreate(today, System.currentTimeMillis() - DateUtils.MINUTE));
    }

    private Checkin today() {
        return onDisk(() -> new CheckinDao(DbHelper.get(context())).get(today));
    }

    private AlertLog missedAlert() {
        return onDisk(() -> new AlertDao(DbHelper.get(context())).getMissedAlert(today));
    }

    private int count(AlertType type) {
        return onDisk(() -> {
            int total = 0;
            for (AlertLog alert : new AlertDao(DbHelper.get(context())).getAll()) {
                if (alert.getType() == type) {
                    total++;
                }
            }
            return total;
        });
    }
}
