package com.sounaks.planethour;

import java.util.TimeZone;

/** A saved location for solar calculations, including its selected display/calculation zone. */
final class TrackerLocation {
    final String name;
    final double latitude;
    final double longitude;
    final String timeZoneId;
    final boolean timeZoneExplicit;

    TrackerLocation(String name, double latitude, double longitude) {
        this(name, latitude, longitude, TimeZone.getDefault().getID(), false);
    }

    TrackerLocation(String name, double latitude, double longitude, String timeZoneId) {
        this(name, latitude, longitude, timeZoneId, true);
    }

    private TrackerLocation(String name, double latitude, double longitude, String timeZoneId,
                            boolean timeZoneExplicit) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Enter a location name");
        if (!Double.isFinite(latitude) || latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (!Double.isFinite(longitude) || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
        this.name = name.trim();
        this.latitude = latitude;
        this.longitude = longitude;
        this.timeZoneId = timeZoneId == null || timeZoneId.trim().isEmpty()
                ? TimeZone.getDefault().getID() : timeZoneId.trim();
        this.timeZoneExplicit = timeZoneExplicit;
    }

    static TrackerLocation newDelhi() {
        return new TrackerLocation("New Delhi, India", 28.6, 77.2, "Asia/Kolkata");
    }

    TimeZone zone() { return TimeZone.getTimeZone(timeZoneId); }

    static String toDdm(double value) {
        int degrees = (int) Math.floor(Math.abs(value));
        int minutes = (int) Math.round((Math.abs(value) - degrees) * 60.0);
        if (minutes == 60) {
            degrees++;
            minutes = 0;
        }
        return String.format(java.util.Locale.ROOT, "%03d%02d", degrees, minutes);
    }

    static double fromDdm(String value, boolean positiveHemisphere) {
        if (value == null || value.length() < 3) throw new IllegalArgumentException("Invalid coordinate");
        int degrees = Integer.parseInt(value.substring(0, value.length() - 2));
        int minutes = Integer.parseInt(value.substring(value.length() - 2));
        double result = degrees + minutes / 60.0;
        return positiveHemisphere ? result : -result;
    }
}
