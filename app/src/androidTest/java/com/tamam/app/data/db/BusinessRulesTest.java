package com.tamam.app.data.db;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.tamam.app.data.model.Adherence;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.DateUtils;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class BusinessRulesTest {

    private static final String DAY = "2026-11-20";

    private Context context;
    private DbHelper helper;
    private ContactDao contacts;
    private MedicineDao medicines;
    private DoseLogDao doses;
    private CheckinDao checkins;
    private AlertDao alerts;

    @Before
    public void createDatabase() {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        helper = DbHelper.createInMemory(context);
        contacts = new ContactDao(helper);
        medicines = new MedicineDao(helper);
        doses = new DoseLogDao(helper);
        checkins = new CheckinDao(helper);
        alerts = new AlertDao(helper);
    }

    @After
    public void closeDatabase() {
        helper.close();
    }

    @Test
    public void allSevenTablesAreCreated() {
        List<String> tables = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'", null)) {
            while (cursor.moveToNext()) {
                tables.add(cursor.getString(0));
            }
        }
        assertTrue(tables.containsAll(Arrays.asList(Schema.SENIOR_PROFILE, Schema.CONTACTS,
                Schema.MEDICINES, Schema.SCHEDULES, Schema.DOSE_LOGS, Schema.CHECKINS,
                Schema.ALERTS)));
    }

    @Test
    public void br1SecondCheckInOnTheSameDayAddsNothing() {
        checkins.getOrCreate(DAY, at("11:00"));
        assertTrue(checkins.markCheckedIn(DAY, at("08:00")));
        checkins.getOrCreate(DAY, at("11:00"));
        assertFalse(checkins.markCheckedIn(DAY, at("09:00")));

        assertEquals(1, checkins.getAll().size());
        assertEquals(at("08:00"), checkins.get(DAY).getCheckedInAt());
    }

    @Test
    public void br2MissedDayHasExactlyOneMissedAlert() {
        checkins.getOrCreate(DAY, at("11:00"));

        assertTrue(checkins.markMissed(DAY));
        assertNotEquals(-1, alerts.insert(alert(AlertType.MISSED_CHECKIN)));
        assertFalse(checkins.markMissed(DAY));
        assertEquals(-1, alerts.insert(alert(AlertType.MISSED_CHECKIN)));

        assertEquals(CheckinStatus.MISSED, checkins.get(DAY).getStatus());
        assertEquals(1, alerts.getAll().size());
    }

    @Test
    public void br3LateCheckInKeepsTheAlertTimeAsEvidence() {
        checkins.getOrCreate(DAY, at("11:00"));
        checkins.markMissed(DAY);
        checkins.setAlertSentAt(DAY, at("11:01"));

        checkins.markCheckedIn(DAY, at("12:00"));

        Checkin checkin = checkins.get(DAY);
        assertEquals(CheckinStatus.CHECKED_IN, checkin.getStatus());
        assertEquals(at("11:01"), checkin.getAlertSentAt());
        assertTrue(checkin.isLate());
        assertFalse(checkins.setAlertSentAt(DAY, at("13:00")));
    }

    @Test
    public void br4ExactlyOneContactIsPrimary() {
        long first = contacts.insert(contact("Sara", "+15555215556"));
        Contact second = contact("Khalid", "+15555215558");
        second.setPrimary(true);
        long secondId = contacts.insert(second);

        assertFalse(contacts.getById(first).isPrimary());
        assertEquals(secondId, contacts.getPrimary().getId());
        assertEquals(secondId, contacts.getAll().get(0).getId());
    }

    @Test
    public void br4DeletingThePrimaryPromotesTheLowestPriority() {
        long first = contacts.insert(contact("Sara", "+15555215556"));
        long second = contacts.insert(contact("Khalid", "+15555215558"));
        contacts.insert(contact("Noura", "+15555215560"));

        contacts.delete(first);

        assertEquals(second, contacts.getPrimary().getId());
    }

    @Test
    public void duplicatePhoneNumbersAreRejected() {
        contacts.insert(contact("Sara", "+15555215556"));

        assertEquals(-1, contacts.insert(contact("Other", "+15555215556")));
        assertEquals(1, contacts.count());
    }

    @Test
    public void atLeastOneContactAlwaysReceivesAlerts() {
        Contact silent = contact("Sara", "+15555215556");
        silent.setReceivesAlerts(false);
        contacts.insert(silent);

        assertEquals(1, contacts.getAlertRecipients().size());
    }

    @Test
    public void br5SoftDeleteHidesTheMedicineAndKeepsItsDoses() {
        Medicine medicine = addMedicine();
        doses.createIfMissing(medicine.getId(), medicine.getSchedules().get(0).getId(),
                at("08:00"));

        medicines.softDelete(medicine.getId());

        assertTrue(medicines.getActive().isEmpty());
        assertEquals(1, doses.getByDay(DAY).size());
        assertThrows(SQLiteConstraintException.class, () -> helper.getWritableDatabase()
                .delete(Schema.MEDICINES, null, null));
    }

    @Test
    public void br6TheSameDoseIsCreatedOnlyOnce() {
        Medicine medicine = addMedicine();
        long scheduleId = medicine.getSchedules().get(0).getId();

        long first = doses.createIfMissing(medicine.getId(), scheduleId, at("08:00"));
        long second = doses.createIfMissing(medicine.getId(), scheduleId, at("08:00"));

        assertEquals(first, second);
        assertEquals(1, doses.getByDay(DAY).size());
    }

    @Test
    public void br7SnoozeIsLimitedToThreeTimes() {
        long id = addDose("08:00");

        assertTrue(doses.markSnoozed(id, at("08:01")));
        assertTrue(doses.markSnoozed(id, at("08:12")));
        assertTrue(doses.markSnoozed(id, at("08:23")));
        assertFalse(doses.markSnoozed(id, at("08:34")));
        assertEquals(3, doses.getById(id).getSnoozeCount());
        assertTrue(doses.markTaken(id, at("08:40")));
    }

    @Test
    public void br7TakenIsFinal() {
        long id = addDose("08:00");
        doses.markTaken(id, at("08:05"));

        assertFalse(doses.markMissed(id));
        assertFalse(doses.markSnoozed(id, at("08:06")));
        assertEquals(DoseStatus.TAKEN, doses.getById(id).getStatus());
    }

    @Test
    public void br7OpenDosesBecomeMissedAfterTheWindow() {
        long old = addDose("08:00");
        Medicine medicine = medicines.getActive().get(0);
        long recent = doses.createIfMissing(medicine.getId(), 0, at("09:30"));

        List<DoseLog> missed = doses.markMissedOlderThan(at("09:00"));

        assertEquals(1, missed.size());
        assertEquals(DoseStatus.MISSED, doses.getById(old).getStatus());
        assertEquals(DoseStatus.PENDING, doses.getById(recent).getStatus());
        assertFalse(doses.markTaken(old, at("09:40")));
    }

    @Test
    public void br8OnlyEmergencyAlertsCanRepeat() {
        assertNotEquals(-1, alerts.insert(alert(AlertType.EMERGENCY)));
        assertNotEquals(-1, alerts.insert(alert(AlertType.EMERGENCY)));
        assertNotEquals(-1, alerts.insert(alert(AlertType.MISSED_CHECKIN)));
        assertEquals(-1, alerts.insert(alert(AlertType.MISSED_CHECKIN)));

        assertEquals(3, alerts.getAll().size());
        assertEquals(2, alerts.getRecent(2).size());
        assertTrue(alerts.existsMissedAlert(DAY));
    }

    @Test
    public void editingScheduleTimesKeepsPastDoses() {
        Medicine medicine = addMedicine();
        long keptId = medicine.getSchedules().get(0).getId();
        long dose = doses.createIfMissing(medicine.getId(),
                medicine.getSchedules().get(1).getId(), at("20:00"));
        medicine.setSchedules(Arrays.asList(new MedicineSchedule("08:00", 1),
                new MedicineSchedule("21:00", MedicineSchedule.EVERY_DAY)));

        medicines.update(medicine);

        Medicine stored = medicines.getById(medicine.getId());
        assertEquals(keptId, stored.getSchedules().get(0).getId());
        assertEquals(1, stored.getSchedules().get(0).getDaysMask());
        assertEquals("21:00", stored.getSchedules().get(1).getTimeOfDay());
        assertEquals(0, doses.getById(dose).getScheduleId());
        assertEquals(at("20:00"), doses.getById(dose).getScheduledAt());
    }

    @Test
    public void adherenceCountsTakenAndMissedOnly() {
        long taken = addDose("08:00");
        Medicine medicine = medicines.getActive().get(0);
        long missed = doses.createIfMissing(medicine.getId(), 0, at("12:00"));
        doses.createIfMissing(medicine.getId(), 0, at("22:00"));
        doses.markTaken(taken, at("08:05"));
        doses.markMissed(missed);

        Adherence adherence = doses.adherence(DateUtils.startOfDay(DAY), DateUtils.endOfDay(DAY));

        assertEquals(1, adherence.getTaken());
        assertEquals(2, adherence.getTotal());
        assertEquals(50, adherence.getPercent());
    }

    @Test
    public void demoDataFillsThirtyDaysAndCanBeLoadedTwice() {
        DemoData demo = new DemoData(context, helper);

        demo.load(DAY);
        demo.load(DAY);

        assertEquals(DemoData.DAYS, checkins.getAll().size());
        assertEquals(2, contacts.count());
        assertEquals(DemoData.DAYS * 3, doses.getAll().size());
    }

    @Test
    public void purgeRemovesOnlyOldHistory() {
        checkins.getOrCreate("2026-01-01", 1);
        checkins.getOrCreate(DAY, at("11:00"));

        HistoryPurger.purge(helper, DAY);

        assertEquals(1, checkins.getAll().size());
    }

    private Medicine addMedicine() {
        Medicine medicine = new Medicine("Metformin", "500 mg", "2026-11-01");
        medicine.setSchedules(Arrays.asList(
                new MedicineSchedule("08:00", MedicineSchedule.EVERY_DAY),
                new MedicineSchedule("20:00", MedicineSchedule.EVERY_DAY)));
        return medicines.getById(medicines.insertWithSchedules(medicine));
    }

    private long addDose(String time) {
        Medicine medicine = addMedicine();
        return doses.createIfMissing(medicine.getId(), medicine.getSchedules().get(0).getId(),
                at(time));
    }

    private Contact contact(String name, String phone) {
        return new Contact(name, phone, null);
    }

    private AlertLog alert(AlertType type) {
        return new AlertLog(type, DAY, at("11:00"), "message", 1);
    }

    private long at(String time) {
        return DateUtils.millisAt(DAY, time);
    }
}
