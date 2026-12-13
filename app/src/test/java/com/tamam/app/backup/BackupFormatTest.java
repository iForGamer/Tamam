package com.tamam.app.backup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.data.model.SeniorProfile;

import org.junit.Test;

public class BackupFormatTest {

    @Test
    public void everythingSurvivesTheRoundTrip() throws BackupException {
        BackupData copy = BackupReader.read(BackupWriter.write(sample()));

        assertEquals("Ahmed", copy.senior.getFullName());
        assertNull(copy.senior.getPhone());
        assertEquals("+15555215556", copy.contacts.get(0).getPhone());
        assertEquals("08:00",
                copy.medicines.get(0).getSchedules().get(0).getTimeOfDay());
        assertNull(copy.medicines.get(0).getEndDate());
        assertEquals(3, copy.doses.get(0).getScheduleId());
        assertEquals("2026-11-27", copy.checkins.get(0).getDay());
        assertNull(copy.alerts.get(0).getLatitude());
        assertEquals("09:30", copy.settings.checkinTime);
    }

    @Test
    public void thePinIsNeverExported() {
        assertFalse(BackupWriter.write(sample()).contains("pin"));
    }

    @Test
    public void emptyFileIsRejected() {
        assertRejected("   ", BackupException.Problem.EMPTY);
    }

    @Test
    public void unreadableFileIsRejected() {
        assertRejected("not json", BackupException.Problem.UNREADABLE);
    }

    @Test
    public void otherJsonIsRejected() {
        assertRejected("{\"app\":\"Other\"}", BackupException.Problem.NOT_TAMAM);
    }

    @Test
    public void newerFormatIsRejected() {
        String text = BackupWriter.write(sample())
                .replace("\"format_version\": 1", "\"format_version\": 2");

        assertRejected(text, BackupException.Problem.NEWER_VERSION);
    }

    @Test
    public void badPhoneNumberIsRejected() {
        String text = BackupWriter.write(sample()).replace("+15555215556", "abc");

        assertRejected(text, BackupException.Problem.INVALID_DATA);
    }

    @Test
    public void unknownStatusIsRejected() {
        String text = BackupWriter.write(sample()).replace("\"PENDING\"", "\"DONE\"");

        assertRejected(text, BackupException.Problem.INVALID_DATA);
    }

    @Test
    public void doseOfAMissingMedicineIsRejected() {
        BackupData data = sample();
        data.doses.get(0).setMedicineId(99);

        assertRejected(BackupWriter.write(data), BackupException.Problem.INVALID_DATA);
    }

    @Test
    public void missingSectionIsRejected() {
        String text = BackupWriter.write(sample()).replace("\"checkins\"", "\"other\"");

        assertRejected(text, BackupException.Problem.INVALID_DATA);
    }

    private void assertRejected(String text, BackupException.Problem expected) {
        BackupException error =
                assertThrows(BackupException.class, () -> BackupReader.read(text));
        assertEquals(expected, error.getProblem());
    }

    private BackupData sample() {
        BackupData data = new BackupData();
        data.createdAt = 1_763_300_000_000L;
        data.senior = new SeniorProfile("Ahmed", null, "Diabetic");
        Contact contact = new Contact("Sara", "+15555215556", "Daughter");
        contact.setId(1);
        contact.setPrimary(true);
        data.contacts.add(contact);
        Medicine medicine = new Medicine("Metformin", "500 mg", "2026-11-01");
        medicine.setId(2);
        MedicineSchedule schedule =
                new MedicineSchedule("08:00", MedicineSchedule.EVERY_DAY);
        schedule.setId(3);
        medicine.getSchedules().add(schedule);
        data.medicines.add(medicine);
        DoseLog dose = new DoseLog();
        dose.setId(4);
        dose.setMedicineId(2);
        dose.setScheduleId(3);
        dose.setScheduledAt(1_763_300_000_000L);
        data.doses.add(dose);
        Checkin checkin = new Checkin();
        checkin.setId(5);
        checkin.setDay("2026-11-27");
        checkin.setDeadlineAt(1_763_300_000_000L);
        data.checkins.add(checkin);
        AlertLog alert = new AlertLog(AlertType.TEST, "2026-11-27", 1, "message", 1);
        alert.setId(6);
        data.alerts.add(alert);
        data.settings.checkinTime = "09:30";
        return data;
    }
}
