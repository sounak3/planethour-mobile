package com.sounaks.planethour;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import java.util.TimeZone;

/** Home-screen counter widget backed by the same SQLite event log as the app. */
public final class TrackerWidgetProvider extends AppWidgetProvider {
    private static final int[] COUNT_IDS = {
            R.id.widget_identity_count, R.id.widget_work_count,
            R.id.widget_education_count, R.id.widget_relation_count
    };
    private static final int[] MINUS_IDS = {
            R.id.widget_identity_minus, R.id.widget_work_minus,
            R.id.widget_education_minus, R.id.widget_relation_minus
    };
    private static final int[] PLUS_IDS = {
            R.id.widget_identity_plus, R.id.widget_work_plus,
            R.id.widget_education_plus, R.id.widget_relation_plus
    };

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        updateCompact(context);
    }

    static void updateAll(Context context) {
        updateCompact(context);
        updateTall(context);
        PlanetWidgetProvider.updateAll(context);
    }

    static void updateCompact(Context context) {
        update(context, TrackerWidgetProvider.class, R.layout.widget_tracker);
    }

    static void updateTall(Context context) {
        update(context, TrackerTallWidgetProvider.class, R.layout.widget_tracker_tall);
    }

    private static void update(Context context, Class<?> providerClass, int layoutId) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        ComponentName component = new ComponentName(context, providerClass);
        int[] ids = manager.getAppWidgetIds(component);
        if (ids.length == 0) return;
        TrackerDatabase db = new TrackerDatabase(context);
        int[] totals;
        try {
            TrackerLocation location = LocationStore.load(context);
            HourSegment current = HoraEngine.currentHora(location,
                    System.currentTimeMillis(), location.zone());
            totals = db.totalsForPlanetDay(current == null ? null : current.name,
                    location, System.currentTimeMillis(), location.zone());
        } finally {
            db.close();
        }

        RemoteViews views = new RemoteViews(context.getPackageName(), layoutId);
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            String label = TrackerDatabase.LABELS[i] + "\n" + totals[i];
            views.setTextViewText(COUNT_IDS[i], label);
            Intent minus = new Intent(context, WidgetTapReceiver.class)
                    .setAction(WidgetTapReceiver.ACTION_TAP)
                    .putExtra(WidgetTapReceiver.EXTRA_CATEGORY, TrackerDatabase.CATEGORIES[i])
                    .putExtra(WidgetTapReceiver.EXTRA_DELTA, -1);
            PendingIntent minusPending = PendingIntent.getBroadcast(context, 8500 + i * 2, minus,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Intent plus = new Intent(context, WidgetTapReceiver.class)
                    .setAction(WidgetTapReceiver.ACTION_TAP)
                    .putExtra(WidgetTapReceiver.EXTRA_CATEGORY, TrackerDatabase.CATEGORIES[i])
                    .putExtra(WidgetTapReceiver.EXTRA_DELTA, 1);
            PendingIntent plusPending = PendingIntent.getBroadcast(context, 8501 + i * 2, plus,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(MINUS_IDS[i], minusPending);
            views.setOnClickPendingIntent(PLUS_IDS[i], plusPending);
        }
        manager.updateAppWidget(ids, views);
    }
}
