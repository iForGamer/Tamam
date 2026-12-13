package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MedicineDao {

    private final DbHelper helper;

    public MedicineDao(DbHelper helper) {
        this.helper = helper;
    }

    public long insertWithSchedules(Medicine medicine) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues values = editableValues(medicine);
            values.put("created_at", medicine.getCreatedAt());
            long id = db.insertOrThrow(Schema.MEDICINES, null, values);
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                insertSchedule(id, schedule);
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public void update(Medicine medicine) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            db.update(Schema.MEDICINES, editableValues(medicine), "_id = ?",
                    Rows.args(medicine.getId()));
            replaceSchedules(medicine);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void softDelete(long id) {
        ContentValues values = new ContentValues();
        values.put("is_active", 0);
        helper.getWritableDatabase().update(Schema.MEDICINES, values, "_id = ?", Rows.args(id));
    }

    public List<Medicine> getActive() {
        return query("is_active = 1", null, "name COLLATE NOCASE ASC");
    }

    public List<Medicine> getAll() {
        return query(null, null, "_id ASC");
    }

    public Medicine getById(long id) {
        List<Medicine> medicines = query("_id = ?", Rows.args(id), null);
        return medicines.isEmpty() ? null : medicines.get(0);
    }

    public MedicineSchedule getScheduleById(long scheduleId) {
        List<MedicineSchedule> schedules = querySchedules("_id = ?", Rows.args(scheduleId));
        return schedules.isEmpty() ? null : schedules.get(0);
    }

    public void insertRaw(Medicine medicine) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues values = editableValues(medicine);
        values.put("_id", medicine.getId());
        values.put("is_active", medicine.isActive() ? 1 : 0);
        values.put("created_at", medicine.getCreatedAt());
        db.insertOrThrow(Schema.MEDICINES, null, values);
        for (MedicineSchedule schedule : medicine.getSchedules()) {
            ContentValues scheduleValues = scheduleValues(medicine.getId(), schedule);
            scheduleValues.put("_id", schedule.getId());
            db.insertOrThrow(Schema.SCHEDULES, null, scheduleValues);
        }
    }

    public void deleteAll() {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.delete(Schema.SCHEDULES, null, null);
        db.delete(Schema.MEDICINES, null, null);
    }

    private void replaceSchedules(Medicine medicine) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Map<String, MedicineSchedule> unmatched = new HashMap<>();
        for (MedicineSchedule schedule : medicine.getSchedules()) {
            unmatched.put(schedule.getTimeOfDay(), schedule);
        }
        for (MedicineSchedule stored : querySchedules("medicine_id = ?",
                Rows.args(medicine.getId()))) {
            MedicineSchedule wanted = unmatched.remove(stored.getTimeOfDay());
            if (wanted == null) {
                db.delete(Schema.SCHEDULES, "_id = ?", Rows.args(stored.getId()));
            } else {
                db.update(Schema.SCHEDULES, scheduleValues(medicine.getId(), wanted), "_id = ?",
                        Rows.args(stored.getId()));
            }
        }
        for (MedicineSchedule added : unmatched.values()) {
            insertSchedule(medicine.getId(), added);
        }
    }

    private void insertSchedule(long medicineId, MedicineSchedule schedule) {
        helper.getWritableDatabase().insertOrThrow(Schema.SCHEDULES, null,
                scheduleValues(medicineId, schedule));
    }

    private ContentValues editableValues(Medicine medicine) {
        ContentValues values = new ContentValues();
        values.put("name", medicine.getName());
        values.put("dosage", medicine.getDosage());
        values.put("notes", medicine.getNotes());
        values.put("start_date", medicine.getStartDate());
        values.put("end_date", medicine.getEndDate());
        return values;
    }

    private ContentValues scheduleValues(long medicineId, MedicineSchedule schedule) {
        ContentValues values = new ContentValues();
        values.put("medicine_id", medicineId);
        values.put("time_of_day", schedule.getTimeOfDay());
        values.put("days_mask", schedule.getDaysMask());
        return values;
    }

    private List<Medicine> query(String selection, String[] args, String order) {
        List<Medicine> medicines = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.MEDICINES, null,
                selection, args, null, null, order)) {
            while (cursor.moveToNext()) {
                Medicine medicine = new Medicine();
                medicine.setId(Rows.number(cursor, "_id"));
                medicine.setName(Rows.text(cursor, "name"));
                medicine.setDosage(Rows.text(cursor, "dosage"));
                medicine.setNotes(Rows.text(cursor, "notes"));
                medicine.setStartDate(Rows.text(cursor, "start_date"));
                medicine.setEndDate(Rows.text(cursor, "end_date"));
                medicine.setActive(Rows.flag(cursor, "is_active"));
                medicine.setCreatedAt(Rows.number(cursor, "created_at"));
                medicines.add(medicine);
            }
        }
        for (Medicine medicine : medicines) {
            medicine.setSchedules(querySchedules("medicine_id = ?", Rows.args(medicine.getId())));
        }
        return medicines;
    }

    private List<MedicineSchedule> querySchedules(String selection, String[] args) {
        List<MedicineSchedule> schedules = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.SCHEDULES, null,
                selection, args, null, null, "time_of_day ASC")) {
            while (cursor.moveToNext()) {
                MedicineSchedule schedule = new MedicineSchedule();
                schedule.setId(Rows.number(cursor, "_id"));
                schedule.setMedicineId(Rows.number(cursor, "medicine_id"));
                schedule.setTimeOfDay(Rows.text(cursor, "time_of_day"));
                schedule.setDaysMask((int) Rows.number(cursor, "days_mask"));
                schedules.add(schedule);
            }
        }
        return schedules;
    }
}
