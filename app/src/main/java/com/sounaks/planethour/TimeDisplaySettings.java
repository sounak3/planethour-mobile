package com.sounaks.planethour;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

/** Shared display-clock settings; calculations and display use the saved place zone. */
final class TimeDisplaySettings {
    private static final String PREFS = "time_options";
    private static final String TWENTY_FOUR_HOUR = "twenty_four_hour";

    private TimeDisplaySettings() {}

    static TimeZone zone(Context context) { return LocationStore.load(context).zone(); }

    static boolean is24Hour(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(TWENTY_FOUR_HOUR, false);
    }

    static void set24Hour(Context context, boolean value) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(TWENTY_FOUR_HOUR, value).apply();
    }

    static String format(Context context, long millis) {
        boolean twentyFour = is24Hour(context);
        SimpleDateFormat format = new SimpleDateFormat(twentyFour ? "HH:mm" : "hh:mm a", Locale.getDefault());
        format.setTimeZone(zone(context));
        String result = format.format(millis);
        return twentyFour ? result : result.toLowerCase(Locale.getDefault());
    }

    static String zoneLabel(Context context) {
        TimeZone zone = zone(context);
        return zone.getID() + " (" + zone.getDisplayName(false, TimeZone.SHORT, Locale.getDefault()) + ")";
    }
}
