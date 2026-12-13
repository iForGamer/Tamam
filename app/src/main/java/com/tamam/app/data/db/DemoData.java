package com.tamam.app.data.db;

import android.content.Context;

import com.tamam.app.R;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.DateUtils;

import java.util.Arrays;
import java.util.Collections;

public class DemoData {

    public static final int DAYS = 30;

    private static final String DEMO_DEADLINE = "11:00";

    private final Context context;
    private final DbHelper helper;

    public DemoData(Context context, DbHelper helper) {
        this.context = context;
        this.helper = helper;
    }

    public void load(String today) {
        helper.runInTransaction(() -> {
            addProfileAndContacts();
            addMedicines(today);
            for (int daysAgo = DAYS; daysAgo >= 1; daysAgo--) {
                String day = DateUtils.plusDays(today, -daysAgo);
                addCheckin(day, daysAgo);
                addDoses(day, daysAgo);
            }
            addAlert(AlertType.EMERGENCY, DateUtils.plusDays(today, -12), "16:20",
                    AlertOutcome.SENT);
            addAlert(AlertType.FALL, DateUtils.plusDays(today, -5), "13:05",
                    AlertOutcome.CANCELLED);
        });
    }

    private void addProfileAndContacts() {
        SeniorProfileDao profiles = new SeniorProfileDao(helper);
        if (profiles.get() == null) {
            profiles.save(new SeniorProfile(text(R.string.demo_senior_name), null, null));
        }
        ContactDao contacts = new ContactDao(helper);
        if (contacts.count() == 0) {
            contacts.insert(new Contact(text(R.string.demo_contact_first_name), "+15555215556",
                    text(R.string.demo_contact_first_relation)));
            contacts.insert(new Contact(text(R.string.demo_contact_second_name), "+15555215558",
                    text(R.string.demo_contact_second_relation)));
        }
    }

    private void addMedicines(String today) {
        MedicineDao medicines = new MedicineDao(helper);
        if (!medicines.getActive().isEmpty()) {
            return;
        }
        String start = DateUtils.plusDays(today, -DAYS);
        Medicine first = new Medicine(text(R.string.demo_medicine_first),
                text(R.string.demo_medicine_first_dosage), start);
        first.setSchedules(Arrays.asList(
                new MedicineSchedule("08:00", MedicineSchedule.EVERY_DAY),
                new MedicineSchedule("20:00", MedicineSchedule.EVERY_DAY)));
        medicines.insertWithSchedules(first);
        Medicine second = new Medicine(text(R.string.demo_medicine_second),
                text(R.string.demo_medicine_second_dosage), start);
        second.setSchedules(Collections.singletonList(
                new MedicineSchedule("14:00", MedicineSchedule.EVERY_DAY)));
        medicines.insertWithSchedules(second);
    }

    private void addCheckin(String day, int daysAgo) {
        CheckinDao checkins = new CheckinDao(helper);
        long deadline = DateUtils.millisAt(day, DEMO_DEADLINE);
        Checkin checkin = checkins.getOrCreate(day, deadline);
        if (checkin.getStatus() != CheckinStatus.PENDING) {
            return;
        }
        boolean missed = daysAgo % 11 == 4;
        boolean late = daysAgo % 7 == 2;
        if (missed || late) {
            checkins.markMissed(day);
            checkins.setAlertSentAt(day, deadline);
            addAlert(AlertType.MISSED_CHECKIN, day, DEMO_DEADLINE, AlertOutcome.SENT);
        }
        if (late) {
            checkins.markCheckedIn(day, deadline + 45 * DateUtils.MINUTE);
            addAlert(AlertType.CHECKIN_UPDATE, day, "11:45", AlertOutcome.SENT);
        } else if (!missed) {
            checkins.markCheckedIn(day, deadline - (90 - daysAgo % 5 * 7) * DateUtils.MINUTE);
        }
    }

    private void addDoses(String day, int daysAgo) {
        DoseLogDao doses = new DoseLogDao(helper);
        int position = 0;
        for (Medicine medicine : new MedicineDao(helper).getActive()) {
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                long scheduledAt = DateUtils.millisAt(day, schedule.getTimeOfDay());
                long id = doses.createIfMissing(medicine.getId(), schedule.getId(), scheduledAt);
                if ((daysAgo + position) % 9 == 4) {
                    doses.markMissed(id);
                } else {
                    doses.markTaken(id, scheduledAt + 5 * DateUtils.MINUTE);
                }
                position++;
            }
        }
    }

    private void addAlert(AlertType type, String day, String time, AlertOutcome outcome) {
        AlertLog alert = new AlertLog(type, day, DateUtils.millisAt(day, time),
                text(R.string.demo_senior_name), 2);
        alert.setOutcome(outcome);
        new AlertDao(helper).insert(alert);
    }

    private String text(int resource) {
        return context.getString(resource);
    }
}
