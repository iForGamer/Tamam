package com.tamam.app.data.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "tamam.db";
    public static final int DB_VERSION = 1;

    private static DbHelper instance;

    public static synchronized DbHelper get(Context context) {
        if (instance == null) {
            instance = new DbHelper(context.getApplicationContext(), DB_NAME);
        }
        return instance;
    }

    public static DbHelper createInMemory(Context context) {
        return new DbHelper(context.getApplicationContext(), null);
    }

    private DbHelper(Context context, String name) {
        super(context, name, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (String sql : Schema.CREATE_STATEMENTS) {
            db.execSQL(sql);
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
    }

    public void runInTransaction(Runnable action) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            action.run();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }
}
