package com.tamam.app.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteQueryBuilder;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.Schema;

public class TamamProvider extends ContentProvider {

    public static final String AUTHORITY = "com.tamam.app.provider";
    public static final Uri MEDICINES_URI =
            Uri.parse("content://" + AUTHORITY + "/medicines");
    public static final Uri CHECKINS_URI = Uri.parse("content://" + AUTHORITY + "/checkins");

    private static final int MEDICINES = 1;
    private static final int CHECKINS = 2;

    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);

    static {
        MATCHER.addURI(AUTHORITY, "medicines", MEDICINES);
        MATCHER.addURI(AUTHORITY, "checkins", CHECKINS);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection,
                        @Nullable String selection, @Nullable String[] selectionArgs,
                        @Nullable String sortOrder) {
        SQLiteQueryBuilder builder = new SQLiteQueryBuilder();
        int match = MATCHER.match(uri);
        if (match == MEDICINES) {
            builder.setTables(Schema.MEDICINES);
            builder.appendWhere("is_active = 1");
        } else if (match == CHECKINS) {
            builder.setTables(Schema.CHECKINS);
        } else {
            throw new IllegalArgumentException("Unknown address " + uri);
        }
        return builder.query(DbHelper.get(getContext()).getReadableDatabase(), projection,
                selection, selectionArgs, null, null, sortOrder);
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        int match = MATCHER.match(uri);
        if (match == MEDICINES) {
            return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".medicines";
        }
        if (match == CHECKINS) {
            return "vnd.android.cursor.dir/vnd." + AUTHORITY + ".checkins";
        }
        return null;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        throw new UnsupportedOperationException("This provider is read-only");
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values,
                      @Nullable String selection, @Nullable String[] selectionArgs) {
        throw new UnsupportedOperationException("This provider is read-only");
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        throw new UnsupportedOperationException("This provider is read-only");
    }
}
