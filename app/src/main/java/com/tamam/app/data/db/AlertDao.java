package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertOutcome;
import com.tamam.app.data.model.AlertType;

import java.util.ArrayList;
import java.util.List;

public class AlertDao {

    private final DbHelper helper;

    public AlertDao(DbHelper helper) {
        this.helper = helper;
    }

    public long insert(AlertLog alert) {
        return helper.getWritableDatabase().insertWithOnConflict(Schema.ALERTS, null,
                toValues(alert), SQLiteDatabase.CONFLICT_IGNORE);
    }

    public AlertLog getById(long id) {
        return first(query("_id = ?", Rows.args(id), null, null));
    }

    public void updateOutcome(long id, AlertOutcome outcome) {
        ContentValues values = new ContentValues();
        values.put("outcome", outcome.name());
        update(id, values);
    }

    public int addFailure(long id) {
        helper.getWritableDatabase().execSQL(
                "UPDATE alerts SET failed_count = failed_count + 1 WHERE _id = ?",
                new Object[]{id});
        AlertLog alert = getById(id);
        return alert == null ? 0 : alert.getFailedCount();
    }

    public void resetForRetry(long id, int recipients) {
        ContentValues values = new ContentValues();
        values.put("outcome", AlertOutcome.PENDING.name());
        values.put("failed_count", 0);
        values.put("recipients", recipients);
        update(id, values);
    }

    public boolean existsMissedAlert(String day) {
        return getMissedAlert(day) != null;
    }

    public AlertLog getMissedAlert(String day) {
        return first(query("day = ? AND type = 'MISSED_CHECKIN'", Rows.args(day), null, null));
    }

    public AlertLog getLatest(AlertType type) {
        return first(query("type = ?", Rows.args(type.name()), "created_at DESC", "1"));
    }

    public List<AlertLog> getRecent(int limit) {
        return query(null, null, "created_at DESC", String.valueOf(limit));
    }

    public List<AlertLog> getRange(String fromDay, String toDay) {
        return query("day BETWEEN ? AND ?", Rows.args(fromDay, toDay), "created_at ASC", null);
    }

    public List<AlertLog> getAll() {
        return query(null, null, "_id ASC", null);
    }

    public void insertRaw(AlertLog alert) {
        ContentValues values = toValues(alert);
        values.put("_id", alert.getId());
        helper.getWritableDatabase().insertOrThrow(Schema.ALERTS, null, values);
    }

    public void delete(String day, AlertType type) {
        helper.getWritableDatabase().delete(Schema.ALERTS, "day = ? AND type = ?",
                Rows.args(day, type.name()));
    }

    public void deleteBefore(String day) {
        helper.getWritableDatabase().delete(Schema.ALERTS, "day < ?", Rows.args(day));
    }

    public void deleteAll() {
        helper.getWritableDatabase().delete(Schema.ALERTS, null, null);
    }

    private void update(long id, ContentValues values) {
        helper.getWritableDatabase().update(Schema.ALERTS, values, "_id = ?", Rows.args(id));
    }

    private ContentValues toValues(AlertLog alert) {
        ContentValues values = new ContentValues();
        values.put("type", alert.getType().name());
        values.put("day", alert.getDay());
        values.put("created_at", alert.getCreatedAt());
        values.put("latitude", alert.getLatitude());
        values.put("longitude", alert.getLongitude());
        values.put("message", alert.getMessage());
        values.put("recipients", alert.getRecipients());
        values.put("failed_count", alert.getFailedCount());
        values.put("outcome", alert.getOutcome().name());
        return values;
    }

    private AlertLog first(List<AlertLog> alerts) {
        return alerts.isEmpty() ? null : alerts.get(0);
    }

    private List<AlertLog> query(String selection, String[] args, String order, String limit) {
        List<AlertLog> alerts = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.ALERTS, null,
                selection, args, null, null, order, limit)) {
            while (cursor.moveToNext()) {
                AlertLog alert = new AlertLog();
                alert.setId(Rows.number(cursor, "_id"));
                alert.setType(AlertType.valueOf(Rows.text(cursor, "type")));
                alert.setDay(Rows.text(cursor, "day"));
                alert.setCreatedAt(Rows.number(cursor, "created_at"));
                alert.setLatitude(Rows.decimal(cursor, "latitude"));
                alert.setLongitude(Rows.decimal(cursor, "longitude"));
                alert.setMessage(Rows.text(cursor, "message"));
                alert.setRecipients((int) Rows.number(cursor, "recipients"));
                alert.setFailedCount((int) Rows.number(cursor, "failed_count"));
                alert.setOutcome(AlertOutcome.valueOf(Rows.text(cursor, "outcome")));
                alerts.add(alert);
            }
        }
        return alerts;
    }
}
