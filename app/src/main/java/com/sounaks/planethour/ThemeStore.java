package com.sounaks.planethour;

import android.content.Context;
import android.graphics.Color;

/** Persistent palettes for the app's non-screensaver screens. */
final class ThemeStore {
    static final String[] NAMES = {"Default", "Indigo", "Ocean", "Forest", "Plum"};
    private static final int[][] PALETTES = {
            {Color.rgb(28,24,21), Color.rgb(42,36,31), Color.rgb(245,238,226), Color.rgb(184,170,152), Color.rgb(218,166,103), Color.rgb(92,78,65), Color.rgb(238,211,168)},
            {Color.rgb(18,20,38), Color.rgb(32,36,66), Color.rgb(239,242,255), Color.rgb(177,186,220), Color.rgb(155,166,245), Color.rgb(83,91,145), Color.rgb(78,88,150)},
            {Color.rgb(13,28,35), Color.rgb(23,48,65), Color.rgb(232,248,250), Color.rgb(157,198,205), Color.rgb(100,202,220), Color.rgb(65,110,125), Color.rgb(70,120,140)},
            {Color.rgb(18,31,24), Color.rgb(30,52,38), Color.rgb(237,248,237), Color.rgb(168,202,174), Color.rgb(125,205,145), Color.rgb(75,112,83), Color.rgb(86,145,96)},
            {Color.rgb(31,20,35), Color.rgb(51,32,57), Color.rgb(250,238,252), Color.rgb(202,170,207), Color.rgb(220,135,220), Color.rgb(111,75,118), Color.rgb(105,61,116)}
    };
    private ThemeStore() {}
    static int selected(Context context) { return Math.max(0, Math.min(NAMES.length - 1,
            context.getSharedPreferences("appearance", Context.MODE_PRIVATE).getInt("theme", 0))); }
    static void select(Context context, int theme) { context.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putInt("theme", theme).apply(); }
    static int background(Context c) { return PALETTES[selected(c)][0]; }
    static int surface(Context c) { return PALETTES[selected(c)][1]; }
    static int text(Context c) { return PALETTES[selected(c)][2]; }
    static int muted(Context c) { return PALETTES[selected(c)][3]; }
    static int accent(Context c) { return PALETTES[selected(c)][4]; }
    static int border(Context c) { return PALETTES[selected(c)][5]; }
    static int selectedRow(Context c) { return PALETTES[selected(c)][6]; }
    /** The hamburger uses the platform popup palette; keep it centralized as well. */
    static int popupBackground(Context c) { return c.getResources().getColor(android.R.color.background_light); }
    static int popupText(Context c) { return c.getResources().getColor(android.R.color.primary_text_light); }
    static int backgroundFor(Context c, int theme) { return PALETTES[Math.max(0, Math.min(NAMES.length - 1, theme))][0]; }
    static int borderFor(Context c, int theme) { return PALETTES[Math.max(0, Math.min(NAMES.length - 1, theme))][5]; }
    static String displayMode(Context c) { return c.getSharedPreferences("appearance", Context.MODE_PRIVATE).getString("planet_display_mode", "icons"); }
    static void setDisplayMode(Context c, String mode) { c.getSharedPreferences("appearance", Context.MODE_PRIVATE).edit().putString("planet_display_mode", mode).apply(); }
}
