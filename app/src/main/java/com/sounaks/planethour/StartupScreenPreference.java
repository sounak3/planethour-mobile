package com.sounaks.planethour;

import android.content.Context;

/** Persists which PlanetHour view should open when launched from its app icon. */
final class StartupScreenPreference {
    private static final String PREFS = "startup_screen";
    private static final String KEY = "screen";
    private static final String LIST = "list";
    private static final String SCREENSAVER = "screensaver";

    private StartupScreenPreference() {}

    static boolean isScreensaver(Context context) {
        return SCREENSAVER.equals(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, LIST));
    }

    static void select(Context context, boolean screensaver) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY, screensaver ? SCREENSAVER : LIST)
                .apply();
    }
}
