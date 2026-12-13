package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.tamam.app.data.model.SeniorProfile;

public class SeniorProfileDao {

    private final DbHelper helper;

    public SeniorProfileDao(DbHelper helper) {
        this.helper = helper;
    }

    public SeniorProfile get() {
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.SENIOR_PROFILE, null,
                "_id = 1", null, null, null, null)) {
            if (!cursor.moveToFirst()) {
                return null;
            }
            return new SeniorProfile(
                    Rows.text(cursor, "full_name"),
                    Rows.text(cursor, "phone"),
                    Rows.text(cursor, "emergency_notes"));
        }
    }

    public void save(SeniorProfile profile) {
        ContentValues values = new ContentValues();
        values.put("_id", 1);
        values.put("full_name", profile.getFullName());
        values.put("phone", profile.getPhone());
        values.put("emergency_notes", profile.getEmergencyNotes());
        helper.getWritableDatabase().insertWithOnConflict(Schema.SENIOR_PROFILE, null, values,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void deleteAll() {
        helper.getWritableDatabase().delete(Schema.SENIOR_PROFILE, null, null);
    }
}
