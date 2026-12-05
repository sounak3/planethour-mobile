package com.sounaks.planethour;

import android.content.Context;
import android.content.SharedPreferences;

final class LocationStore {
    private static final String PREFS = "planet_hour_tracker";
    private static final String NAME = "location_name";
    private static final String LATITUDE = "location_latitude";
    private static final String LONGITUDE = "location_longitude";
    private static final String TIME_ZONE = "location_time_zone";

    private LocationStore() {}

    static TrackerLocation load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String name = prefs.getString(NAME, null);
        if (name == null) return TrackerLocation.newDelhi();
        double latitude = Double.longBitsToDouble(
                prefs.getLong(LATITUDE, Double.doubleToLongBits(28.6)));
        double longitude = Double.longBitsToDouble(
                prefs.getLong(LONGITUDE, Double.doubleToLongBits(77.2)));
        String savedZone = prefs.getString(TIME_ZONE, null);
        return savedZone == null
                ? new TrackerLocation(name, latitude, longitude)
                : new TrackerLocation(name, latitude, longitude, savedZone);
    }

    static void save(Context context, TrackerLocation location) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(NAME, location.name)
                .putLong(LATITUDE, Double.doubleToLongBits(location.latitude))
                .putLong(LONGITUDE, Double.doubleToLongBits(location.longitude))
                .putString(TIME_ZONE, location.timeZoneId)
                .apply();
    }
}
