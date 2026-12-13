package com.tamam.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.alarm.DoseManager;
import com.tamam.app.alarm.DoseScheduler;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.MedicineDao;
import com.tamam.app.data.model.DoseLog;
import com.tamam.app.data.model.Medicine;
import com.tamam.app.data.model.MedicineSchedule;
import com.tamam.app.util.AppExecutors;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MedicinesViewModel extends AndroidViewModel {

    public static class Row {
        final Medicine medicine;
        final long nextAt;
        // A dose that is due now and not yet taken (null when nothing is waiting).
        final DoseLog openDose;

        Row(Medicine medicine, long nextAt, DoseLog openDose) {
            this.medicine = medicine;
            this.nextAt = nextAt;
            this.openDose = openDose;
        }
    }

    private final MutableLiveData<List<Row>> rows = new MutableLiveData<>();

    public MedicinesViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<List<Row>> getRows() {
        return rows;
    }

    void load() {
        AppExecutors.disk(this::loadNow);
    }

    void take(long doseId) {
        AppExecutors.disk(() -> {
            new DoseManager(getApplication()).take(doseId);
            loadNow();
        });
    }

    void delete(long medicineId) {
        AppExecutors.disk(() -> {
            new DoseManager(getApplication()).deleteMedicine(medicineId);
            loadNow();
        });
    }

    private void loadNow() {
        List<Row> result = new ArrayList<>();
        long now = System.currentTimeMillis();
        DbHelper helper = DbHelper.get(getApplication());
        // The oldest waiting dose of each medicine.
        Map<Long, DoseLog> open = new HashMap<>();
        for (DoseLog dose : new DoseLogDao(helper).getOpen()) {
            DoseLog known = open.get(dose.getMedicineId());
            if (known == null || dose.getScheduledAt() < known.getScheduledAt()) {
                open.put(dose.getMedicineId(), dose);
            }
        }
        for (Medicine medicine : new MedicineDao(helper).getActive()) {
            long next = -1;
            for (MedicineSchedule schedule : medicine.getSchedules()) {
                long time = DoseScheduler.nextOccurrence(schedule, medicine, now);
                if (time != -1 && (next == -1 || time < next)) {
                    next = time;
                }
            }
            result.add(new Row(medicine, next, open.get(medicine.getId())));
        }
        rows.postValue(result);
    }
}
