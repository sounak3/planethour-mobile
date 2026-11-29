package com.sounaks.planethour;

import android.content.Context;
import io.github.intellecat.ephemera.Ayanamsa;
import io.github.intellecat.ephemera.Body;
import io.github.intellecat.ephemera.Ephemera;
import io.github.intellecat.ephemera.Position;

/** Offline sidereal sign labels backed by the MIT-licensed Ephemera Android binding. */
final class ZodiacEngine {
    private static boolean loaded;
    private static final String[] SIGNS = {"Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"};
    private ZodiacEngine() {}
    static String label(Context context, String name, long millis) {
        boolean ketu = name != null && name.toLowerCase(java.util.Locale.ROOT).startsWith("ketu");
        Body body = ketu ? Body.MEAN_NODE : body(name);
        if (body == null) return null;
        try {
            if (!loaded) loaded = Ephemera.loadEmbedded();
            if (!loaded) return null;
            double jd = Ephemera.julianDates(millis).getUt();
            Position position = Ephemera.position(body, jd);
            double ayanamsa = ayanamsa(context) == null ? 0.0
                    : Ephemera.ayanamsa(ayanamsa(context), Ephemera.utToTt(jd));
            double sidereal = normalize(position.getLongitude() + (ketu ? 180.0 : 0.0) - ayanamsa);
            String result = "In " + SIGNS[(int) Math.floor(sidereal / 30.0)];
            return position.isRetrograde() ? result + " (R)" : result;
        } catch (Throwable ignored) { return null; }
    }
    private static Ayanamsa ayanamsa(Context c) {
        String key = ZodiacSettings.AYANAMSA_KEYS[ZodiacSettings.ayanamsa(c)];
        return "NONE".equals(key) ? null : Ayanamsa.valueOf(key);
    }
    private static Body body(String name) {
        if (name == null) return null;
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if (n.startsWith("sun")) return Body.SUN;
        if (n.startsWith("moon")) return Body.MOON;
        if (n.startsWith("mercury")) return Body.MERCURY;
        if (n.startsWith("venus")) return Body.VENUS;
        if (n.startsWith("mars")) return Body.MARS;
        if (n.startsWith("jupiter")) return Body.JUPITER;
        if (n.startsWith("saturn")) return Body.SATURN;
        if (n.startsWith("rahu")) return Body.MEAN_NODE;
        return null;
    }
    private static double normalize(double value) { value %= 360.0; return value < 0 ? value + 360.0 : value; }
}
