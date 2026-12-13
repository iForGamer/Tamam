package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.CheckinStatus;

import java.util.ArrayList;
import java.util.List;

public class CheckinDao {

    private final DbHelper helper;

    public CheckinDao(DbHelper helper) {
        this.helper = helper;
    }

    public Checkin getOrCreate(String day, long deadlineAt) {
        ContentValues values = new ContentValues();
        values.put("day", day);
        values.put("deadline_at", deadlineAt);
        helper.getWritableDatabase().insertWithOnConflict(Schema.CHECKINS, null, values,
                SQLiteDatabase.CONFLICT_IGNORE);
        return get(day);
    }

    public Checkin get(String day) {
        List<Checkin> checkins = query("day = ?", Rows.args(day), null);
        return checkins.isEmpty() ? null : checkins.get(0);
    }

    public boolean markCheckedIn(String day, long checkedInAt) {
        ContentValues values = new ContentValues();
        values.put("status", CheckinStatus.CHECKED_IN.name());
        values.put("checked_in_at", checkedInAt);
        return helper.getWritableDatabase().update(Schema.CHECKINS, values,
                "day = ? AND status <> 'CHECKED_IN'", Rows.args(day)) == 1;
    }

    public boolean markMissed(String day) {
        ContentValues values = new ContentValues();
        values.put("status", CheckinStatus.MISSED.name());
        return helper.getWritableDatabase().update(Schema.CHECKINS, values,
                "day = ? AND status = 'PENDING'", Rows.args(day)) == 1;
    }

    public boolean setAlertSentAt(String day, long sentAt) {
        ContentValues values = new ContentValues();
        values.put("alert_sent_at", sentAt);
        return helper.getWritableDatabase().update(Schema.CHECKINS, values,
                "day = ? AND alert_sent_at IS NULL", Rows.args(day)) == 1;
    }

    public void updateDeadline(String day, long deadlineAt) {
        ContentValues values = new ContentValues();
        values.put("deadline_at", deadlineAt);
        helper.getWritableDatabase().update(Schema.CHECKINS, values,
                "day = ? AND status = 'PENDING'", Rows.args(day));
    }

    public List<Checkin> getRange(String fromDay, String toDay) {
        return query("day BETWEEN ? AND ?", Rows.args(fromDay, toDay), "day DESC");
    }

    public List<Checkin> getAll() {
        return query(null, null, "_id ASC");
    }

    public void insertRaw(Checkin checkin) {
        ContentValues values = new ContentValues();
        values.put("_id", checkin.getId());
        values.put("day", checkin.getDay());
        values.put("status", checkin.getStatus().name());
        if (checkin.getCheckedInAt() > 0) {
            values.put("checked_in_at", checkin.getCheckedInAt());
        }
        if (checkin.getAlertSentAt() > 0) {
            values.put("alert_sent_at", checkin.getAlertSentAt());
        }
        values.put("deadline_at", checkin.getDeadlineAt());
        helper.getWritableDatabase().insertOrThrow(Schema.CHECKINS, null, values);
    }

    public void delete(String day) {
        helper.getWritableDatabase().delete(Schema.CHECKINS, "day = ?", Rows.args(day));
    }

    public void deleteBefore(String day) {
        helper.getWritableDatabase().delete(Schema.CHECKINS, "day < ?", Rows.args(day));
    }

    public void deleteAll() {
        helper.getWritableDatabase().delete(Schema.CHECKINS, null, null);
    }

    private List<Checkin> query(String selection, String[] args, String order) {
        List<Checkin> checkins = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.CHECKINS, null,
                selection, args, null, null, order)) {
            while (cursor.moveToNext()) {
                Checkin checkin = new Checkin();
                checkin.setId(Rows.number(cursor, "_id"));
                checkin.setDay(Rows.text(cursor, "day"));
                checkin.setStatus(CheckinStatus.valueOf(Rows.text(cursor, "status")));
                checkin.setCheckedInAt(Rows.number(cursor, "checked_in_at"));
                checkin.setAlertSentAt(Rows.number(cursor, "alert_sent_at"));
                checkin.setDeadlineAt(Rows.number(cursor, "deadline_at"));
                checkins.add(checkin);
            }
        }
        return checkins;
    }
}
