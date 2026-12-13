package com.tamam.app;

import android.content.Context;

import androidx.test.platform.app.InstrumentationRegistry;

import com.tamam.app.alarm.ReminderManager;
import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.ContactDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.Contact;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.Prefs;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;

final class AppState {

    private AppState() {
    }

    static Context context() {
        return InstrumentationRegistry.getInstrumentation().getTargetContext();
    }

    static <T> T onDisk(Callable<T> task) {
        FutureTask<T> future = new FutureTask<>(task);
        AppExecutors.disk(future);
        try {
            return future.get();
        } catch (ExecutionException e) {
            throw new AssertionError(e.getCause());
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
    }

    static void run(Runnable task) {
        onDisk(() -> {
            task.run();
            return null;
        });
    }

    static void reset() {
        run(() -> {
            Context context = context();
            ReminderManager.cancelAll(context);
            DbHelper helper = DbHelper.get(context);
            new AlertDao(helper).deleteAll();
            new CheckinDao(helper).deleteAll();
            new DoseLogDao(helper).deleteAll();
            new MedicineDao(helper).deleteAll();
            new ContactDao(helper).deleteAll();
            new SeniorProfileDao(helper).deleteAll();
            new Prefs(context).clear();
        });
    }

    static void setUpFamily() {
        run(() -> {
            DbHelper helper = DbHelper.get(context());
            new SeniorProfileDao(helper).save(new SeniorProfile("Ahmed", null, null));
            new ContactDao(helper).insert(new Contact("Sara", "+15555215556", null));
            Prefs prefs = new Prefs(context());
            prefs.setOnboardingDone(true);
            prefs.setMonitoringStartDay(DateUtils.today());
            prefs.setLastDoseSyncAt(System.currentTimeMillis());
        });
    }
}
