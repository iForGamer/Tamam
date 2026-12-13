package com.tamam.app;

import static com.tamam.app.AppState.context;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

import android.content.ContentValues;
import android.database.Cursor;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.tamam.app.backup.BackupData;
import com.tamam.app.backup.BackupException;
import com.tamam.app.backup.BackupManager;
import com.tamam.app.backup.BackupReader;
import com.tamam.app.backup.BackupWriter;
import com.tamam.app.data.TamamProvider;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DemoData;
import com.tamam.app.util.PinManager;
import com.tamam.app.util.Prefs;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class StorageTest {

    private static final String DAY = "2026-11-20";

    private DbHelper source;
    private DbHelper target;

    @Before
    public void createDatabases() {
        AppState.reset();
        source = DbHelper.createInMemory(context());
        target = DbHelper.createInMemory(context());
        new DemoData(context(), source).load(DAY);
    }

    @After
    public void closeDatabases() {
        source.close();
        target.close();
        AppState.reset();
    }

    @Test
    public void restoreRecreatesEveryRecordWithItsId() throws BackupException {
        BackupData original = new BackupManager(context(), source).collect();

        new BackupManager(context(), target)
                .replaceData(BackupReader.read(BackupWriter.write(original)));

        BackupData restored = new BackupManager(context(), target).collect();
        assertEquals(original.getContacts().size(), restored.getContacts().size());
        assertEquals(original.getMedicines().size(), restored.getMedicines().size());
        assertEquals(original.getDoses().size(), restored.getDoses().size());
        assertEquals(original.getCheckins().size(), restored.getCheckins().size());
        assertEquals(original.getAlerts().size(), restored.getAlerts().size());
        assertEquals(original.getDoses().get(5).getId(), restored.getDoses().get(5).getId());
        assertEquals(original.getDoses().get(5).getScheduleId(),
                restored.getDoses().get(5).getScheduleId());
    }

    @Test
    public void failedRestoreLeavesTheOldDataUntouched() {
        BackupManager manager = new BackupManager(context(), source);
        BackupData broken = manager.collect();
        broken.getDoses().get(0).setMedicineId(999);

        assertThrows(RuntimeException.class, () -> manager.replaceData(broken));

        BackupData after = manager.collect();
        assertEquals(broken.getContacts().size(), after.getContacts().size());
        assertEquals(broken.getDoses().size(), after.getDoses().size());
        assertNotEquals(999, after.getDoses().get(0).getMedicineId());
    }

    @Test
    public void pinIsStoredAsASaltedHashAndLocksAfterFiveTries() {
        Prefs prefs = new Prefs(context());
        PinManager pins = new PinManager(prefs);
        pins.setPin("4821");
        assertNotEquals("4821", prefs.getPinHash());

        for (int attempt = 1; attempt < PinManager.MAX_ATTEMPTS; attempt++) {
            assertEquals(PinManager.Result.WRONG, pins.check("0000", 1_000));
        }
        assertEquals(PinManager.Result.LOCKED, pins.check("0000", 1_000));
        assertEquals(PinManager.Result.LOCKED, pins.check("4821", 2_000));

        assertEquals(PinManager.Result.CORRECT,
                pins.check("4821", 1_000 + PinManager.LOCK_MILLIS));
    }

    @Test
    public void contentProviderCanBeReadButNotChanged() {
        try (Cursor cursor = context().getContentResolver()
                .query(TamamProvider.MEDICINES_URI, null, null, null, null)) {
            assertNotNull(cursor);
        }
        assertThrows(UnsupportedOperationException.class, () -> context().getContentResolver()
                .insert(TamamProvider.CHECKINS_URI, new ContentValues()));
    }
}
