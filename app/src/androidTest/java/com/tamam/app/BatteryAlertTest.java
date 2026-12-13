package com.tamam.app;

import static com.tamam.app.AppState.context;
import static com.tamam.app.AppState.onDisk;
import static com.tamam.app.AppState.run;
import static org.junit.Assert.assertEquals;

import android.os.ParcelFileDescriptor;
import android.os.SystemClock;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.tamam.app.alarm.BatteryMonitor;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.AlertLog;
import com.tamam.app.data.model.AlertType;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

@RunWith(AndroidJUnit4.class)
public class BatteryAlertTest {

    private static final long BROADCAST_DELAY = 1_500L;

    @Before
    public void prepare() throws IOException {
        AppState.reset();
        AppState.setUpFamily();
        shell("dumpsys battery unplug");
    }

    @After
    public void clean() throws IOException {
        shell("dumpsys battery reset");
        AppState.reset();
    }

    @Test
    public void lowBatteryIsReportedOnceUntilItRecovers() throws IOException {
        shell("dumpsys battery set level 80");
        check();
        assertEquals(0, count());

        shell("dumpsys battery set level 10");
        check();
        check();
        assertEquals(1, count());

        shell("dumpsys battery set level 60");
        check();
        shell("dumpsys battery set level 12");
        check();
        assertEquals(2, count());
    }

    private void check() {
        run(() -> new BatteryMonitor(context()).check());
    }

    private int count() {
        return onDisk(() -> {
            int total = 0;
            for (AlertLog alert : new AlertDao(DbHelper.get(context())).getAll()) {
                if (alert.getType() == AlertType.LOW_BATTERY) {
                    total++;
                }
            }
            return total;
        });
    }

    private void shell(String command) throws IOException {
        ParcelFileDescriptor output = InstrumentationRegistry.getInstrumentation()
                .getUiAutomation().executeShellCommand(command);
        try (InputStream stream = new FileInputStream(output.getFileDescriptor())) {
            while (stream.read() != -1) {
                Thread.yield();
            }
        } finally {
            output.close();
        }
        SystemClock.sleep(BROADCAST_DELAY);
    }
}
