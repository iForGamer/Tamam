package com.tamam.app;

import static com.tamam.app.AppState.context;
import static com.tamam.app.AppState.onDisk;
import static com.tamam.app.AppState.run;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.tamam.app.alarm.DoseManager;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class DoseFlowTest {

    private final long dueAt = wholeMinute(System.currentTimeMillis() - 5 * DateUtils.MINUTE);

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
    public void reminderThenSnoozeThenTaken() {
        long id = dueDose(addMedicine(dueAt));
        assertEquals(DoseStatus.PENDING, dose(id).getStatus());

        run(() -> manager().snooze(id));
        assertEquals(DoseStatus.SNOOZED, dose(id).getStatus());
        assertEquals(1, dose(id).getSnoozeCount());

        run(() -> manager().take(id));
        assertEquals(DoseStatus.TAKEN, dose(id).getStatus());
        assertTrue(dose(id).getActedAt() > 0);
    }

    @Test
    public void timeoutMarksTheDoseMissed() {
        long id = dueDose(addMedicine(dueAt));

        run(() -> manager().onTimeout(id));
        run(() -> manager().take(id));

        assertEquals(DoseStatus.MISSED, dose(id).getStatus());
    }

    @Test
    public void missedDoseNoticeIsSentOnlyWhenSwitchedOn() {
        long id = dueDose(addMedicine(dueAt));
        run(() -> new Prefs(context()).setMissedDoseNoticeEnabled(true));

        run(() -> manager().onTimeout(id));

        AlertLog notice = onDisk(() -> new AlertDao(DbHelper.get(context()))
                .getLatest(AlertType.MISSED_DOSE));
        assertTrue(notice.getMessage().contains("Metformin"));
        assertEquals(1, notice.getRecipients());
    }

    @Test
    public void deletingAMedicineSkipsTheOpenDoseAndKeepsHistory() {
        Medicine medicine = addMedicine(dueAt);
        long id = dueDose(medicine);

        run(() -> manager().deleteMedicine(medicine.getId()));

        assertEquals(DoseStatus.SKIPPED, dose(id).getStatus());
        assertTrue(onDisk(() -> medicines().getActive()).isEmpty());
        assertEquals(1, allDoses().size());
    }

    @Test
    public void dosesDueWhileThePhoneWasOffAreRecordedAsMissed() {
        long earlier = wholeMinute(System.currentTimeMillis() - 3 * 60 * DateUtils.MINUTE);
        addMedicine(earlier);
        run(() -> new Prefs(context())
                .setLastDoseSyncAt(earlier - 2 * DateUtils.DAY_MILLIS - DateUtils.MINUTE));

        run(() -> manager().syncDueDoses());
        run(() -> manager().syncDueDoses());

        List<DoseLog> doses = allDoses();
        assertEquals(3, doses.size());
        for (DoseLog dose : doses) {
            assertEquals(DoseStatus.MISSED, dose.getStatus());
        }
    }

    private Medicine addMedicine(long time) {
        return onDisk(() -> {
            Medicine medicine = new Medicine("Metformin", null,
                    DateUtils.plusDays(DateUtils.today(), -10));
            medicine.setSchedules(Collections.singletonList(new MedicineSchedule(
                    DateUtils.timeOf(time), MedicineSchedule.EVERY_DAY)));
            return medicines().getById(medicines().insertWithSchedules(medicine));
        });
    }

    private long dueDose(Medicine medicine) {
        return onDisk(() -> manager()
                .onDoseDue(medicine.getSchedules().get(0).getId(), dueAt).getId());
    }

    private DoseLog dose(long id) {
        return onDisk(() -> new DoseLogDao(DbHelper.get(context())).getById(id));
    }

    private List<DoseLog> allDoses() {
        return onDisk(() -> new DoseLogDao(DbHelper.get(context())).getAll());
    }

    private MedicineDao medicines() {
        return new MedicineDao(DbHelper.get(context()));
    }

    private DoseManager manager() {
        return new DoseManager(context());
    }

    private static long wholeMinute(long time) {
        return time - time % DateUtils.MINUTE;
    }
}
