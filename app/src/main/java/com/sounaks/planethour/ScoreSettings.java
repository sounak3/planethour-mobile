package com.sounaks.planethour;

import android.content.Context;

/** Preferences controlling the initial and bounded score adjustment in a prompt. */
final class ScoreSettings {
    private static final String PREFS = "score_options";
    private static final String DEFAULT_DELTA = "default_delta";
    private static final String MAX_CHANGE = "max_change";
    private static final String DISALLOW_ZERO = "disallow_zero";

    private ScoreSettings() {}

    static int defaultDelta(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(DEFAULT_DELTA, -1) < 0 ? -1 : 1;
    }

    static int maxChange(Context context) {
        int value = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getInt(MAX_CHANGE, 2);
        return value == 2 || value == 3 ? value : 1;
    }

    static boolean disallowZero(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getBoolean(DISALLOW_ZERO, true);
    }

    static void save(Context context, int defaultDelta, int maxChange, boolean disallowZero) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(DEFAULT_DELTA, defaultDelta < 0 ? -1 : 1)
                .putInt(MAX_CHANGE, maxChange == 2 || maxChange == 3 ? maxChange : 1)
                .putBoolean(DISALLOW_ZERO, disallowZero)
                .apply();
    }
}
