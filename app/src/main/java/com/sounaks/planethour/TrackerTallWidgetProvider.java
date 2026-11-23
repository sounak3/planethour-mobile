package com.sounaks.planethour;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;

/** Four-counter tall widget, backed by the same on-device history as the compact widget. */
public final class TrackerTallWidgetProvider extends AppWidgetProvider {
    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        TrackerWidgetProvider.updateTall(context);
    }
}
