package com.sounaks.planethour;

import android.content.Context;

final class StatusBarPreference {
    private StatusBarPreference() {}
    static boolean isEnabled(Context c) {
        return c.getSharedPreferences("appearance", Context.MODE_PRIVATE)
                .getBoolean("status_bar_hora", true);
    }
    static void setEnabled(Context c, boolean enabled) {
        c.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit()
                .putBoolean("status_bar_hora", enabled).apply();
    }
}
