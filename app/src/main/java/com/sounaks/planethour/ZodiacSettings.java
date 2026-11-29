package com.sounaks.planethour;

import android.content.Context;

final class ZodiacSettings {
    static final String[] AYANAMSA_NAMES = {
            "Lahiri ayanamsa (Sidereal Vedic)",
            "Raman ayanamsa (Sidereal Vedic)",
            "Krishnamurti ayanamsa (Sidereal Vedic)",
            "Fagan-Bradley ayanamsa (Sidereal Western)",
            "No ayanamsa (Tropical Western)"
    };
    static final String[] AYANAMSA_KEYS = {"LAHIRI", "RAMAN", "KRISHNAMURTI", "FAGAN_BRADLEY", "NONE"};
    private ZodiacSettings() {}
    static boolean enabled(Context c) { return c.getSharedPreferences("zodiac", Context.MODE_PRIVATE).getBoolean("enabled", false); }
    static void setEnabled(Context c, boolean value) { c.getSharedPreferences("zodiac", Context.MODE_PRIVATE).edit().putBoolean("enabled", value).apply(); }
    static int ayanamsa(Context c) { return Math.max(0, Math.min(AYANAMSA_KEYS.length - 1, c.getSharedPreferences("zodiac", Context.MODE_PRIVATE).getInt("ayanamsa", 0))); }
    static void setAyanamsa(Context c, int value) { c.getSharedPreferences("zodiac", Context.MODE_PRIVATE).edit().putInt("ayanamsa", value).apply(); }
}
