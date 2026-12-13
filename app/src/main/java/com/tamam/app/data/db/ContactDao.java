package com.tamam.app.data.db;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.tamam.app.data.model.Contact;

import java.util.ArrayList;
import java.util.List;

public class ContactDao {

    private static final String DISPLAY_ORDER = "is_primary DESC, priority ASC, _id ASC";

    private final DbHelper helper;

    public ContactDao(DbHelper helper) {
        this.helper = helper;
    }

    public long insert(Contact contact) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            boolean primary = contact.isPrimary() || count() == 0;
            ContentValues values = editableValues(contact);
            values.put("priority", highestPriority() + 1);
            values.put("is_primary", primary ? 1 : 0);
            values.put("created_at", contact.getCreatedAt());
            long id = db.insertWithOnConflict(Schema.CONTACTS, null, values,
                    SQLiteDatabase.CONFLICT_IGNORE);
            if (id != -1) {
                if (primary) {
                    makeOnlyPrimary(id);
                }
                ensureAlertRecipient();
            }
            db.setTransactionSuccessful();
            return id;
        } finally {
            db.endTransaction();
        }
    }

    public boolean update(Contact contact) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            Contact stored = getById(contact.getId());
            if (stored == null) {
                return false;
            }
            ContentValues values = editableValues(contact);
            values.put("is_primary", stored.isPrimary() || contact.isPrimary() ? 1 : 0);
            int rows = db.updateWithOnConflict(Schema.CONTACTS, values, "_id = ?",
                    Rows.args(contact.getId()), SQLiteDatabase.CONFLICT_IGNORE);
            if (rows == 1) {
                if (contact.isPrimary()) {
                    makeOnlyPrimary(contact.getId());
                }
                ensureAlertRecipient();
            }
            db.setTransactionSuccessful();
            return rows == 1;
        } finally {
            db.endTransaction();
        }
    }

    public void delete(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            Contact stored = getById(id);
            if (stored != null) {
                db.delete(Schema.CONTACTS, "_id = ?", Rows.args(id));
                if (stored.isPrimary()) {
                    promoteNextContact();
                }
                ensureAlertRecipient();
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Contact> getAll() {
        return query(null, null, DISPLAY_ORDER);
    }

    public Contact getById(long id) {
        return first(query("_id = ?", Rows.args(id), null));
    }

    public Contact getPrimary() {
        return first(query("is_primary = 1", null, null));
    }

    public List<Contact> getAlertRecipients() {
        return query("receives_alerts = 1", null, DISPLAY_ORDER);
    }

    public int count() {
        return (int) DatabaseUtils.queryNumEntries(helper.getReadableDatabase(), Schema.CONTACTS);
    }

    public boolean isOnlyAlertRecipient(long id) {
        List<Contact> recipients = getAlertRecipients();
        return recipients.size() == 1 && recipients.get(0).getId() == id;
    }

    public void insertRaw(Contact contact) {
        ContentValues values = editableValues(contact);
        values.put("_id", contact.getId());
        values.put("priority", contact.getPriority());
        values.put("is_primary", contact.isPrimary() ? 1 : 0);
        values.put("created_at", contact.getCreatedAt());
        helper.getWritableDatabase().insertOrThrow(Schema.CONTACTS, null, values);
    }

    public void deleteAll() {
        helper.getWritableDatabase().delete(Schema.CONTACTS, null, null);
    }

    private ContentValues editableValues(Contact contact) {
        ContentValues values = new ContentValues();
        values.put("name", contact.getName());
        values.put("phone", contact.getPhone());
        values.put("relationship", contact.getRelationship());
        values.put("receives_alerts", contact.isReceivesAlerts() ? 1 : 0);
        return values;
    }

    private int highestPriority() {
        return (int) DatabaseUtils.longForQuery(helper.getReadableDatabase(),
                "SELECT IFNULL(MAX(priority), 0) FROM contacts", null);
    }

    private void makeOnlyPrimary(long id) {
        SQLiteDatabase db = helper.getWritableDatabase();
        ContentValues others = new ContentValues();
        others.put("is_primary", 0);
        db.update(Schema.CONTACTS, others, "_id <> ?", Rows.args(id));
        ContentValues chosen = new ContentValues();
        chosen.put("is_primary", 1);
        db.update(Schema.CONTACTS, chosen, "_id = ?", Rows.args(id));
    }

    private void promoteNextContact() {
        Contact next = first(query(null, null, "priority ASC, _id ASC"));
        if (next != null) {
            makeOnlyPrimary(next.getId());
        }
    }

    private void ensureAlertRecipient() {
        if (count() > 0 && getAlertRecipients().isEmpty()) {
            ContentValues values = new ContentValues();
            values.put("receives_alerts", 1);
            helper.getWritableDatabase().update(Schema.CONTACTS, values, "is_primary = 1", null);
        }
    }

    private Contact first(List<Contact> contacts) {
        return contacts.isEmpty() ? null : contacts.get(0);
    }

    private List<Contact> query(String selection, String[] args, String order) {
        List<Contact> contacts = new ArrayList<>();
        try (Cursor cursor = helper.getReadableDatabase().query(Schema.CONTACTS, null,
                selection, args, null, null, order)) {
            while (cursor.moveToNext()) {
                Contact contact = new Contact();
                contact.setId(Rows.number(cursor, "_id"));
                contact.setName(Rows.text(cursor, "name"));
                contact.setPhone(Rows.text(cursor, "phone"));
                contact.setRelationship(Rows.text(cursor, "relationship"));
                contact.setPrimary(Rows.flag(cursor, "is_primary"));
                contact.setPriority((int) Rows.number(cursor, "priority"));
                contact.setReceivesAlerts(Rows.flag(cursor, "receives_alerts"));
                contact.setCreatedAt(Rows.number(cursor, "created_at"));
                contacts.add(contact);
            }
        }
        return contacts;
    }
}
