package com.tamam.app.data.db;

import com.tamam.app.util.DateUtils;

public final class HistoryPurger {

    public static final int KEEP_DAYS = 180;

    private HistoryPurger() {
    }

    public static void purge(DbHelper helper, String today) {
        String oldestKept = DateUtils.plusDays(today, -KEEP_DAYS);
        helper.runInTransaction(() -> {
            new DoseLogDao(helper).deleteBefore(DateUtils.startOfDay(oldestKept));
            new CheckinDao(helper).deleteBefore(oldestKept);
            new AlertDao(helper).deleteBefore(oldestKept);
        });
    }
}
