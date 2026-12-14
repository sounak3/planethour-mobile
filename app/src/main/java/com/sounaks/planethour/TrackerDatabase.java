package com.sounaks.planethour;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Local append-only tap history shared by the popup and home-screen widget. */
final class TrackerDatabase extends SQLiteOpenHelper {
    static final String[] CATEGORIES = {"identity", "work", "education", "relation"};
    static final String[] LABELS = {"Self", "Work", "Learning", "Relation"};
    static final String SOURCE_POPUP = "popup";
    static final String SOURCE_WIDGET = "widget";

    private static final String DB_NAME = "planet_hour_tracker.db";
    private static final int DB_VERSION = 3;
    private static final String TABLE = "tap_events";

    TrackerDatabase(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "event_time_seconds INTEGER NOT NULL,"
                + "category TEXT NOT NULL CHECK(category IN ('identity','work','education','relation')),"
                + "delta INTEGER NOT NULL CHECK(delta IN (-1,1)),"
                + "source TEXT NOT NULL CHECK(source IN ('popup','widget')),"
                + "hora_start_millis INTEGER NOT NULL,"
                + "hora_end_millis INTEGER NOT NULL,"
                + "hora_planet TEXT NOT NULL,"
                + "scores INTEGER NOT NULL DEFAULT 0 CHECK(scores IN (0,1)))");
        db.execSQL("CREATE INDEX tap_events_time_idx ON " + TABLE + "(event_time_seconds)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE + " ADD COLUMN scores INTEGER NOT NULL DEFAULT 0 CHECK(scores IN (0,1))");
            db.execSQL("UPDATE " + TABLE + " SET scores = 1");
        }
        if (oldVersion < 3) {
            db.execSQL("UPDATE " + TABLE + " SET hora_planet = 'Rahu' WHERE hora_planet LIKE 'Rahu%'");
            db.execSQL("UPDATE " + TABLE + " SET hora_planet = 'Ketu' WHERE hora_planet LIKE 'Ketu%'");
        }
    }

    synchronized void append(String category, int delta, String source, HourSegment hora, long eventSeconds) {
        append(category, delta, source, hora, eventSeconds, false);
    }

    synchronized void append(String category, int delta, String source, HourSegment hora,
                             long eventSeconds, boolean scores) {
        if (!isCategory(category)) throw new IllegalArgumentException("Unknown counter");
        if (delta != 1 && delta != -1) throw new IllegalArgumentException("Delta must be +1 or -1");
        if (!SOURCE_POPUP.equals(source) && !SOURCE_WIDGET.equals(source)) {
            throw new IllegalArgumentException("Unknown event source");
        }
        ContentValues values = new ContentValues();
        values.put("event_time_seconds", eventSeconds);
        values.put("category", category);
        values.put("delta", delta);
        values.put("source", source);
        values.put("hora_start_millis", hora.startMillis);
        values.put("hora_end_millis", hora.endMillis);
        values.put("hora_planet", scorePlanetName(hora.name));
        values.put("scores", scores ? 1 : 0);
        getWritableDatabase().insertOrThrow(TABLE, null, values);
    }

    synchronized int[] totals() {
        return totalsForPlanet(null);
    }

    synchronized int[] totalsForPlanet(String planet) {
        int[] totals = new int[CATEGORIES.length];
        String selection = planet == null ? null : "hora_planet = ?";
        String[] args = planet == null ? null : new String[]{planet};
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT category, COALESCE(SUM(delta), 0) FROM " + TABLE
                        + (selection == null ? "" : " WHERE " + selection)
                        + " GROUP BY category", args)) {
            while (cursor.moveToNext()) {
                int index = indexOf(cursor.getString(0));
                if (index >= 0) totals[index] = cursor.getInt(1);
            }
        }
        return totals;
    }

    synchronized int[] totalsForPeriod(HourSegment period) {
        int[] totals = new int[CATEGORIES.length];
        if (period == null) return totals;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT category, COALESCE(SUM(delta), 0) FROM " + TABLE
                        + " WHERE hora_start_millis = ? AND hora_end_millis = ? GROUP BY category",
                new String[]{Long.toString(period.startMillis), Long.toString(period.endMillis)})) {
            while (cursor.moveToNext()) {
                int index = indexOf(cursor.getString(0));
                if (index >= 0) totals[index] = cursor.getInt(1);
            }
        }
        return totals;
    }

    synchronized int[] totalsForPlanetToday(String planet, long nowMillis) {
        return totalsForPlanetToday(planet, nowMillis, java.util.TimeZone.getDefault());
    }

    synchronized int[] totalsForPlanetToday(String planet, long nowMillis, java.util.TimeZone zone) {
        return totalsForPlanetDay(planet, null, nowMillis, zone);
    }

    synchronized int[] totalsForPlanetDay(String planet, TrackerLocation location, long referenceMillis,
                                           java.util.TimeZone zone) {
        int[] totals = new int[CATEGORIES.length];
        if (planet == null) return totals;
        long[] bounds;
        try {
            bounds = location == null ? civilDayBounds(referenceMillis, zone)
                    : HoraEngine.planetaryDayBounds(location, referenceMillis, zone);
        } catch (RuntimeException ignored) {
            bounds = civilDayBounds(referenceMillis, zone);
        }
        long from = bounds[0] / 1000L;
        long to = bounds[1] / 1000L;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT category, COALESCE(SUM(delta), 0) FROM " + TABLE
                        + " WHERE hora_planet = ? AND event_time_seconds >= ? AND event_time_seconds < ? GROUP BY category",
                new String[]{planet, Long.toString(from), Long.toString(to)})) {
            while (cursor.moveToNext()) {
                int index = indexOf(cursor.getString(0));
                if (index >= 0) totals[index] = cursor.getInt(1);
            }
        }
        return totals;
    }

    synchronized boolean hasScoresForPeriod(HourSegment period) {
        if (period == null) return false;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT 1 FROM " + TABLE
                        + " WHERE hora_start_millis = ? AND hora_end_millis = ? AND scores = 1 LIMIT 1",
                new String[]{Long.toString(period.startMillis), Long.toString(period.endMillis)})) {
            return cursor.moveToFirst();
        }
    }

    private static long[] civilDayBounds(long referenceMillis, java.util.TimeZone zone) {
        java.util.Calendar day = java.util.Calendar.getInstance(zone);
        day.setTimeInMillis(referenceMillis);
        day.set(java.util.Calendar.HOUR_OF_DAY, 0);
        day.set(java.util.Calendar.MINUTE, 0);
        day.set(java.util.Calendar.SECOND, 0);
        day.set(java.util.Calendar.MILLISECOND, 0);
        return new long[]{day.getTimeInMillis(), day.getTimeInMillis() + 86400000L};
    }

    synchronized int[][] totalsByPlanet(String[] planets) {
        return totalsByPlanet(planets, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    synchronized int[][] totalsByPlanet(String[] planets, long fromSeconds, long toSeconds) {
        int[][] totals = new int[planets.length][CATEGORIES.length];
        boolean bounded = fromSeconds != Long.MIN_VALUE || toSeconds != Long.MAX_VALUE;
        String[] args = bounded ? new String[]{Long.toString(fromSeconds), Long.toString(toSeconds)} : null;
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT hora_planet, category, COALESCE(SUM(delta), 0) FROM " + TABLE
                        + (bounded ? " WHERE event_time_seconds >= ? AND event_time_seconds < ?" : "")
                        + " GROUP BY hora_planet, category", args)) {
            while (cursor.moveToNext()) {
                int planetIndex = -1;
                for (int i = 0; i < planets.length; i++) {
                    if (planets[i].equalsIgnoreCase(cursor.getString(0))) { planetIndex = i; break; }
                }
                int categoryIndex = indexOf(cursor.getString(1));
                if (planetIndex >= 0 && categoryIndex >= 0) totals[planetIndex][categoryIndex] = cursor.getInt(2);
            }
        }
        return totals;
    }

    /** Counts distinct scored hora periods per planet in the selected event-time range. */
    synchronized int[] distinctScoredPeriodsByPlanet(String[] planets, long fromSeconds, long toSeconds) {
        int[] counts = new int[planets.length];
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT hora_planet, hora_start_millis, hora_end_millis FROM " + TABLE
                        + " WHERE scores = 1 AND event_time_seconds >= ? AND event_time_seconds < ?"
                        + " GROUP BY hora_planet, hora_start_millis, hora_end_millis",
                new String[]{Long.toString(fromSeconds), Long.toString(toSeconds)})) {
            while (cursor.moveToNext()) {
                String planet = cursor.getString(0);
                for (int i = 0; i < planets.length; i++) {
                    if (planets[i].equalsIgnoreCase(planet)) {
                        counts[i]++;
                        break;
                    }
                }
            }
        }
        return counts;
    }

    synchronized void clearAll() { getWritableDatabase().delete(TABLE, null, null); }

    synchronized Cursor eventsBetween(long fromSeconds, long toSeconds) {
        return getReadableDatabase().query(TABLE,
                new String[]{"id", "event_time_seconds", "category", "delta", "source",
                        "hora_start_millis", "hora_end_millis", "hora_planet", "scores"},
                "event_time_seconds >= ? AND event_time_seconds < ?",
                new String[]{Long.toString(fromSeconds), Long.toString(toSeconds)},
                null, null, "event_time_seconds ASC, id ASC");
    }

    static boolean isCategory(String category) { return indexOf(category) >= 0; }

    private static String scorePlanetName(String name) {
        if (name != null && name.startsWith("Rahu")) return "Rahu";
        if (name != null && name.startsWith("Ketu")) return "Ketu";
        return name;
    }

    private static int indexOf(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equals(category)) return i;
        return -1;
    }
}
