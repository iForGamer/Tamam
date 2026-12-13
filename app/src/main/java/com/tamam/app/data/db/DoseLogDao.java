package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;

import com.tamam.app.data.model.Adherence;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.DoseStatus;
import com.tamam.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

public class DoseLogDao {

    public static final int MAX_SNOOZES = 3;

    private static final String SELECT = "SELECT d.*, m.name AS medicine_name, "
            + "m.dosage AS medicine_dosage FROM dose_logs d "
            + "JOIN medicines m ON m._id = d.medicine_id ";
    private static final String OPEN = "status IN ('PENDING','SNOOZED')";

    private final DbHelper helper;

    public DoseLogDao(DbHelper helper) {
        this.helper = helper;
    }

    public long createIfMissing(long medicineId, long scheduleId, long scheduledAt) {
        insertIgnore(medicineId, scheduleId, scheduledAt, DoseStatus.PENDING);
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.DOSE_LOGS,
                new String[]{"_id"}, "medicine_id = ? AND scheduled_at = ?",
                Rows.args(medicineId, scheduledAt), null, null, null)) {
            return cursor.moveToFirst() ? cursor.getLong(0) : -1;
        }
    }

    public boolean insertMissedIfAbsent(long medicineId, long scheduleId, long scheduledAt) {
        return insertIgnore(medicineId, scheduleId, scheduledAt, DoseStatus.MISSED) != -1;
    }

    public boolean markTaken(long id, long takenAt) {
        ContentValues values = new ContentValues();
        values.put("status", DoseStatus.TAKEN.name());
        values.put("acted_at", takenAt);
        return helper.getWritableDatabase().update(Schema.DOSE_LOGS, values,
                "_id = ? AND " + OPEN, Rows.args(id)) == 1;
    }

    public boolean markSnoozed(long id, long snoozedAt) {
        try (SQLiteStatement statement = helper.getWritableDatabase().compileStatement(
                "UPDATE dose_logs SET status = 'SNOOZED', snooze_count = snooze_count + 1, "
                        + "acted_at = ? WHERE _id = ? AND snooze_count < ? AND " + OPEN)) {
            statement.bindLong(1, snoozedAt);
            statement.bindLong(2, id);
            statement.bindLong(3, MAX_SNOOZES);
            return statement.executeUpdateDelete() == 1;
        }
    }

    public boolean markMissed(long id) {
        return close(id, DoseStatus.MISSED);
    }

    public boolean markSkipped(long id) {
        return close(id, DoseStatus.SKIPPED);
    }

    public List<DoseLog> markMissedOlderThan(long cutoff) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            List<DoseLog> overdue = query("WHERE d." + OPEN + " AND d.scheduled_at <= ?",
                    Rows.args(cutoff));
            for (DoseLog dose : overdue) {
                markMissed(dose.getId());
                dose.setStatus(DoseStatus.MISSED);
            }
            db.setTransactionSuccessful();
            return overdue;
        } finally {
            db.endTransaction();
        }
    }

    public DoseLog getById(long id) {
        List<DoseLog> doses = query("WHERE d._id = ?", Rows.args(id));
        return doses.isEmpty() ? null : doses.get(0);
    }

    public List<DoseLog> getOpen() {
        return query("WHERE d." + OPEN + " ORDER BY d.scheduled_at ASC", null);
    }

    public List<DoseLog> getByDay(String day) {
        return getRange(DateUtils.startOfDay(day), DateUtils.endOfDay(day));
    }

    public List<DoseLog> getRange(long from, long to) {
        return query("WHERE d.scheduled_at BETWEEN ? AND ? ORDER BY d.scheduled_at ASC",
                Rows.args(from, to));
    }

    public Adherence adherence(long from, long to) {
        int taken = 0;
        int missed = 0;
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT status, COUNT(*) FROM dose_logs WHERE scheduled_at BETWEEN ? AND ? "
                        + "GROUP BY status", Rows.args(from, to))) {
            while (cursor.moveToNext()) {
                DoseStatus status = DoseStatus.valueOf(cursor.getString(0));
                if (status == DoseStatus.TAKEN) {
                    taken = cursor.getInt(1);
                } else if (status == DoseStatus.MISSED) {
                    missed = cursor.getInt(1);
                }
            }
        }
        return new Adherence(taken, missed);
    }

    public List<DoseLog> getAll() {
        return query("ORDER BY d._id ASC", null);
    }

    public void insertRaw(DoseLog dose) {
        ContentValues values = new ContentValues();
        values.put("_id", dose.getId());
        values.put("medicine_id", dose.getMedicineId());
        if (dose.getScheduleId() > 0) {
            values.put("schedule_id", dose.getScheduleId());
        }
        values.put("scheduled_at", dose.getScheduledAt());
        values.put("status", dose.getStatus().name());
        if (dose.getActedAt() > 0) {
            values.put("acted_at", dose.getActedAt());
        }
        values.put("snooze_count", dose.getSnoozeCount());
        helper.getWritableDatabase().insertOrThrow(Schema.DOSE_LOGS, null, values);
    }

    public void deleteBefore(long time) {
        helper.getWritableDatabase().delete(Schema.DOSE_LOGS, "scheduled_at < ?",
                Rows.args(time));
    }

    public void deleteAll() {
        helper.getWritableDatabase().delete(Schema.DOSE_LOGS, null, null);
    }

    private boolean close(long id, DoseStatus status) {
        ContentValues values = new ContentValues();
        values.put("status", status.name());
        return helper.getWritableDatabase().update(Schema.DOSE_LOGS, values,
                "_id = ? AND " + OPEN, Rows.args(id)) == 1;
    }

    private long insertIgnore(long medicineId, long scheduleId, long scheduledAt,
                              DoseStatus status) {
        ContentValues values = new ContentValues();
        values.put("medicine_id", medicineId);
        if (scheduleId > 0) {
            values.put("schedule_id", scheduleId);
        }
        values.put("scheduled_at", scheduledAt);
        values.put("status", status.name());
        return helper.getWritableDatabase().insertWithOnConflict(Schema.DOSE_LOGS, null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
    }

    private List<DoseLog> query(String clause, String[] args) {
        List<DoseLog> doses = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().rawQuery(SELECT + clause, args)) {
            while (cursor.moveToNext()) {
                DoseLog dose = new DoseLog();
                dose.setId(Rows.number(cursor, "_id"));
                dose.setMedicineId(Rows.number(cursor, "medicine_id"));
                dose.setScheduleId(Rows.number(cursor, "schedule_id"));
                dose.setScheduledAt(Rows.number(cursor, "scheduled_at"));
                dose.setStatus(DoseStatus.valueOf(Rows.text(cursor, "status")));
                dose.setActedAt(Rows.number(cursor, "acted_at"));
                dose.setSnoozeCount((int) Rows.number(cursor, "snooze_count"));
                dose.setMedicineName(Rows.text(cursor, "medicine_name"));
                dose.setMedicineDosage(Rows.text(cursor, "medicine_dosage"));
                doses.add(dose);
            }
        }
        return doses;
    }
}
