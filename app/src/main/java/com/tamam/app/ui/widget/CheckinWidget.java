package com.tamam.app.ui.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.tamam.app.R;
import com.tamam.app.alarm.CheckinManager;
import com.tamam.app.alarm.NotificationActionReceiver;
import com.tamam.app.data.db.CheckinDao;
import com.tamam.app.data.db.DbHelper;
import com.tamam.app.data.model.Checkin;
import com.tamam.app.ui.StatusText;
import com.tamam.app.util.AppExecutors;
import com.tamam.app.util.DateUtils;
import com.tamam.app.util.LocaleHelper;

public class CheckinWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        refresh(context);
    }

    public static void refresh(Context context) {
        Context appContext = context.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(appContext);
        if (manager == null) {
            return;
        }
        int[] widgetIds = manager.getAppWidgetIds(
                new ComponentName(appContext, CheckinWidget.class));
        if (widgetIds.length == 0) {
            return;
        }
        AppExecutors.disk(() -> {
            Context texts = LocaleHelper.localized(appContext);
            CheckinManager checkins = new CheckinManager(appContext);
            String today = DateUtils.today();
            Checkin checkin = new CheckinDao(DbHelper.get(appContext)).get(today);
            RemoteViews views = new RemoteViews(appContext.getPackageName(),
                    R.layout.widget_checkin);
            views.setTextViewText(R.id.widget_status, StatusText.title(texts,
                    checkins.currentState(), checkin, checkins.reminderTimeFor(today)));
            views.setTextViewText(R.id.widget_button,
                    texts.getString(R.string.action_im_ok));
            Intent checkIn = new Intent(appContext, NotificationActionReceiver.class)
                    .setAction(NotificationActionReceiver.ACTION_CHECK_IN);
            views.setOnClickPendingIntent(R.id.widget_button, PendingIntent.getBroadcast(
                    appContext, 0, checkIn,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(widgetIds, views);
        });
    }
}
