package com.sounaks.planethour;

import java.util.Locale;

final class PlanetSymbols {
    private PlanetSymbols() {}
    static String symbol(String name) {
        String key = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (key.startsWith("saturn")) return "♄";
        if (key.startsWith("jupiter")) return "♃";
        if (key.startsWith("mars")) return "♂";
        if (key.startsWith("sun")) return "☉";
        if (key.startsWith("venus")) return "♀";
        if (key.startsWith("mercury")) return "☿";
        if (key.startsWith("moon")) return "☾";
        if (key.startsWith("rahu")) return "☊";
        if (key.startsWith("ketu")) return "☋";
        if (key.startsWith("gulika")) return "⧖";
        if (key.startsWith("yama")) return "☠";
        return "•";
    }
}
