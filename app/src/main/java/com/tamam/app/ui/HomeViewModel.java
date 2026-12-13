package com.tamam.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.R;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.alarm.DoseScheduler;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;

import java.util.List;

public class HomeViewModel extends AndroidViewModel {

    public static class HomeData {
        CheckinManager.State state;
        Checkin checkin;
        long reminderAt;
        long deadlineAt;
        String dueMedicine;
        String nextMedicine;
        long nextMedicineAt;
    }

    private final MutableLiveData<HomeData> data = new MutableLiveData<>();
    private final MutableLiveData<Integer> message = new MutableLiveData<>();

    public HomeViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<HomeData> getData() {
        return data;
    }

    LiveData<Integer> getMessage() {
        return message;
    }

    void messageShown() {
        message.setValue(null);
    }

    void load() {
        AppExecutors.disk(this::loadNow);
    }

    void checkIn() {
        AppExecutors.disk(() -> {
            CheckinManager.Result result = new CheckinManager(getApplication()).checkIn();
            message.postValue(result == CheckinManager.Result.ALREADY_CHECKED_IN
                    ? R.string.home_already_checked_in : R.string.home_check_in_saved);
            loadNow();
        });
    }

    private void loadNow() {
        CheckinManager manager = new CheckinManager(getApplication());
        manager.evaluateToday();
        DbHelper helper = DbHelper.get(getApplication());
        String today = DateUtils.today();
        HomeData home = new HomeData();
        home.state = manager.currentState();
        home.checkin = new CheckinDao(helper).get(today);
        home.reminderAt = manager.reminderTimeFor(today);
        home.deadlineAt = home.checkin == null ? manager.deadlineFor(today)
                : home.checkin.getDeadlineAt();
        List<DoseLog> open = new DoseLogDao(helper).getOpen();
        if (!open.isEmpty()) {
            home.dueMedicine = open.get(0).getMedicineName();
        }
        addNextMedicine(home, new MedicineDao(helper).getActive());
        data.postValue(home);
    }

    private void addNextMedicine(HomeData home, List<Medicine> medicines) {
        long now = System.currentTimeMillis();
        for (Medicine medicine : medicines) {
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                long next = DoseScheduler.nextOccurrence(schedule, medicine, now);
                if (next != -1 && (home.nextMedicine == null || next < home.nextMedicineAt)) {
                    home.nextMedicine = medicine.getName();
                    home.nextMedicineAt = next;
                }
            }
        }
    }
}
