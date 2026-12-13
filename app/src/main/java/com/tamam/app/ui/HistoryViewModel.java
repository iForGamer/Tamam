package com.tamam.app.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tamam.app.data.db.AlertDao;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.db.DoseLogDao;
import com.tamam.app.data.db.SeniorProfileDao;
import com.tamam.app.data.model.SeniorProfile;
import com.tamam.app.history.DayRange;
import com.tamam.app.history.HistoryBuilder;
import com.tamam.app.history.HistoryFilter;
import com.tamam.app.history.HistoryReport;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;

import java.time.DayOfWeek;
import java.time.temporal.WeekFields;
import java.util.Locale;

public class HistoryViewModel extends AndroidViewModel {

    static class Result {
        final HistoryReport report;
        final String seniorName;

        Result(HistoryReport report, String seniorName) {
            this.report = report;
            this.seniorName = seniorName;
        }
    }

    private final MutableLiveData<Result> result = new MutableLiveData<>();
    private HistoryFilter filter = HistoryFilter.THIS_WEEK;
    private String customFrom;
    private String customTo;

    public HistoryViewModel(@NonNull Application application) {
        super(application);
    }

    LiveData<Result> getResult() {
        return result;
    }

    HistoryFilter getFilter() {
        return filter;
    }

    String getCustomFrom() {
        return customFrom;
    }

    String getCustomTo() {
        return customTo;
    }

    void select(HistoryFilter chosen, String from, String to) {
        filter = chosen;
        customFrom = from;
        customTo = to;
        load();
    }

    void load() {
        DayOfWeek firstDay = WeekFields.of(Locale.getDefault()).getFirstDayOfWeek();
        DayRange range = filter.range(DateUtils.today(), customFrom, customTo, firstDay);
        AppExecutors.disk(() -> {
            DbHelper helper = DbHelper.get(getApplication());
            long from = DateUtils.startOfDay(range.getFrom());
            long to = DateUtils.endOfDay(range.getTo());
            HistoryReport report = HistoryBuilder.build(range,
                    new CheckinDao(helper).getRange(range.getFrom(), range.getTo()),
                    new DoseLogDao(helper).getRange(from, to),
                    new AlertDao(helper).getRange(range.getFrom(), range.getTo()));
            SeniorProfile profile = new SeniorProfileDao(helper).get();
            result.postValue(new Result(report,
                    profile == null ? "" : profile.getFullName()));
        });
    }
}
