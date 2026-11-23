package com.sounaks.planethour;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Local append-only tap history shared by the popup and home-screen widget. */
final class TrackerDatabase extends SQLiteOpenHelper {
    static final String[] CATEGORIES = {"identity", "work", "education", "relation"};
    static final String[] LABELS = {"Identity", "Work", "Education", "Relation"};
    static final String SOURCE_POPUP = "popup";
    static final String SOURCE_WIDGET = "widget";

    private static final String DB_NAME = "planet_hour_tracker.db";
    private static final int DB_VERSION = 1;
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
                + "hora_planet TEXT NOT NULL)");
        db.execSQL("CREATE INDEX tap_events_time_idx ON " + TABLE + "(event_time_seconds)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Schema migrations are added here as the data model grows.
    }

    synchronized void append(String category, int delta, String source, HourSegment hora, long eventSeconds) {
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
        values.put("hora_planet", hora.name);
        getWritableDatabase().insertOrThrow(TABLE, null, values);
    }

    synchronized int[] totals() {
        int[] totals = new int[CATEGORIES.length];
        try (Cursor cursor = getReadableDatabase().rawQuery(
                "SELECT category, COALESCE(SUM(delta), 0) FROM " + TABLE + " GROUP BY category", null)) {
            while (cursor.moveToNext()) {
                int index = indexOf(cursor.getString(0));
                if (index >= 0) totals[index] = cursor.getInt(1);
            }
        }
        return totals;
    }

    synchronized Cursor eventsBetween(long fromSeconds, long toSeconds) {
        return getReadableDatabase().query(TABLE,
                new String[]{"id", "event_time_seconds", "category", "delta", "source",
                        "hora_start_millis", "hora_end_millis", "hora_planet"},
                "event_time_seconds >= ? AND event_time_seconds < ?",
                new String[]{Long.toString(fromSeconds), Long.toString(toSeconds)},
                null, null, "event_time_seconds ASC, id ASC");
    }

    static boolean isCategory(String category) { return indexOf(category) >= 0; }

    private static int indexOf(String category) {
        for (int i = 0; i < CATEGORIES.length; i++) if (CATEGORIES[i].equals(category)) return i;
        return -1;
    }
}
