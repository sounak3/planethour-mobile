package com.sounaks.planethour;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.util.TimeZone;

/** Applies an explicit plus or minus widget tap to the shared local event log. */
public final class WidgetTapReceiver extends BroadcastReceiver {
    static final String ACTION_TAP = "com.sounaks.planethour.action.WIDGET_TAP";
    static final String EXTRA_CATEGORY = "counter_category";
    static final String EXTRA_DELTA = "counter_delta";

    @Override
    public void onReceive(Context context, Intent intent) {
        String category = intent == null ? null : intent.getStringExtra(EXTRA_CATEGORY);
        int delta = intent == null ? -1 : intent.getIntExtra(EXTRA_DELTA, -1);
        if (!ACTION_TAP.equals(intent == null ? null : intent.getAction())
                || !TrackerDatabase.isCategory(category) || (delta != 1 && delta != -1)) return;

        long now = System.currentTimeMillis();
        TrackerLocation location = LocationStore.load(context);
        HourSegment hora = HoraEngine.currentHora(location, now, location.zone());
        if (hora == null) return;
        TrackerDatabase db = new TrackerDatabase(context);
        try {
            db.append(category, delta, TrackerDatabase.SOURCE_WIDGET, hora, now / 1000L, true);
            for (HourSegment period : HoraEngine.aroundNow(location, now, location.zone())) {
                if (period.special && (period.name.startsWith("Rahu") || period.name.startsWith("Ketu"))
                        && now >= period.startMillis && now < period.endMillis) {
                    db.append(category, delta, TrackerDatabase.SOURCE_WIDGET, period, now / 1000L, true);
                }
            }
        } finally {
            db.close();
        }
        TrackerWidgetProvider.updateAll(context);
    }
}
