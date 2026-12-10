package com.sounaks.planethour;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.TimeZone;

/** Hora and kaalam schedule, calculated in the saved location's selected timezone. */
final class HoraEngine {
    private static final String[] PLANETS = {"Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"};
    private static final int[] RAHU_SLOT = {7, 1, 6, 4, 5, 3, 2};
    /** Daytime Gulika eighths, zero-based: Sunday 7th through Saturday 1st. */
    private static final int[] GULIKA_SLOT = {6, 5, 4, 3, 2, 1, 0};
    /** Nighttime Gulika eighths, zero-based, using the fifth-weekday-lord sequence. */
    private static final int[] NIGHT_GULIKA_SLOT = {2, 1, 0, 6, 5, 4, 3};
    private static final int[] YAMAGANDAM_SLOT = {4, 3, 2, 1, 0, 6, 5};
    private static final String[] SPECIAL_NAMES = {"Rahu Kaal", "Gulika Kaal", "Yamaganda", "Ketu Kaal"};

    private HoraEngine() {}

    static List<HourSegment> forDate(TrackerLocation location, int year, int month, int dayOfMonth, TimeZone phoneZone) {
        Calendar date = Calendar.getInstance(phoneZone);
        date.clear();
        date.set(year, month, dayOfMonth, 12, 0, 0);

        PlaceRecord place = solarPlace(location, date, phoneZone);
        Date thisNoon = date.getTime();
        long sunrise = place.getRiseOrSetTime(thisNoon, true);
        long sunset = place.getRiseOrSetTime(thisNoon, false);
        Calendar tomorrowNoon = (Calendar) date.clone();
        tomorrowNoon.add(Calendar.DATE, 1);
        PlaceRecord tomorrowPlace = solarPlace(location, tomorrowNoon, phoneZone);
        long tomorrowSunrise = tomorrowPlace.getRiseOrSetTime(tomorrowNoon.getTime(), true);

        if (sunset <= sunrise || tomorrowSunrise <= sunset) {
            throw new IllegalArgumentException("Sunrise and sunset could not be calculated for this location and date");
        }

        int weekday = date.get(Calendar.DAY_OF_WEEK);
        int firstPlanet = firstPlanet(weekday);
        long dayDuration = sunset - sunrise;
        long nightDuration = tomorrowSunrise - sunset;
        List<HourSegment> periods = new ArrayList<>(32);
        long cursor = sunrise;
        int planet = firstPlanet;
        for (int slot = 0; slot < 12; slot++) {
            long end = slot == 11 ? sunset : sunrise + (dayDuration * (slot + 1)) / 12;
            periods.add(new HourSegment(PLANETS[planet], cursor, end, true, false));
            cursor = end;
            planet = (planet + 1) % PLANETS.length;
        }

        cursor = sunset;
        for (int slot = 0; slot < 12; slot++) {
            long end = slot == 11 ? tomorrowSunrise : sunset + (nightDuration * (slot + 1)) / 12;
            periods.add(new HourSegment(PLANETS[planet], cursor, end, false, false));
            cursor = end;
            planet = (planet + 1) % PLANETS.length;
        }

        addSpecial(periods, "Rahu Kaal", sunrise, sunset, RAHU_SLOT[weekdayIndex(weekday)], true);
        addSpecial(periods, "Gulika Kaal", sunrise, sunset, GULIKA_SLOT[weekdayIndex(weekday)], true);
        addSpecial(periods, "Yamaganda", sunrise, sunset, YAMAGANDAM_SLOT[weekdayIndex(weekday)], true);
        addSpecial(periods, "Ketu Kaal", sunrise, sunset, 7 - RAHU_SLOT[weekdayIndex(weekday)], true);

        int nightRahuSlot = 7 - RAHU_SLOT[weekdayIndex(weekday)];
        addSpecial(periods, "Rahu Kaal", sunset, tomorrowSunrise, nightRahuSlot, false);
        addSpecial(periods, "Gulika Kaal", sunset, tomorrowSunrise,
                NIGHT_GULIKA_SLOT[weekdayIndex(weekday)], false);
        addSpecial(periods, "Yamaganda", sunset, tomorrowSunrise,
                7 - YAMAGANDAM_SLOT[weekdayIndex(weekday)], false);
        addSpecial(periods, "Ketu Kaal", sunset, tomorrowSunrise, 7 - nightRahuSlot, false);

        Collections.sort(periods, new java.util.Comparator<HourSegment>() {
            @Override
            public int compare(HourSegment left, HourSegment right) {
                return Long.compare(left.startMillis, right.startMillis);
            }
        });
        return periods;
    }

    static List<HourSegment> aroundNow(TrackerLocation location, long nowMillis, TimeZone phoneZone) {
        Calendar today = Calendar.getInstance(phoneZone);
        today.setTimeInMillis(nowMillis);
        List<HourSegment> all = new ArrayList<>(72);
        Calendar date = (Calendar) today.clone();
        date.add(Calendar.DATE, -1);
        for (int i = 0; i < 3; i++) {
            all.addAll(forDate(location, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                    date.get(Calendar.DAY_OF_MONTH), phoneZone));
            date.add(Calendar.DATE, 1);
        }
        return all;
    }

    /** Returns the planetary day date: the civil date before sunrise still belongs to yesterday. */
    static Calendar planetaryDateAt(TrackerLocation location, long nowMillis, TimeZone phoneZone) {
        Calendar planetaryDate = Calendar.getInstance(phoneZone);
        planetaryDate.setTimeInMillis(nowMillis);
        Calendar civilDate = (Calendar) planetaryDate.clone();
        try {
            List<HourSegment> schedule = forDate(location, civilDate.get(Calendar.YEAR),
                    civilDate.get(Calendar.MONTH), civilDate.get(Calendar.DAY_OF_MONTH), phoneZone);
            long sunrise = Long.MAX_VALUE;
            for (HourSegment segment : schedule) {
                if (!segment.special && segment.daytime) sunrise = Math.min(sunrise, segment.startMillis);
            }
            if (nowMillis < sunrise) planetaryDate.add(Calendar.DATE, -1);
        } catch (RuntimeException ignored) {
            // Keep the civil date if sunrise cannot be calculated for this location/date.
        }
        planetaryDate.set(Calendar.HOUR_OF_DAY, 12);
        planetaryDate.set(Calendar.MINUTE, 0);
        planetaryDate.set(Calendar.SECOND, 0);
        planetaryDate.set(Calendar.MILLISECOND, 0);
        return planetaryDate;
    }

    /** Returns the sunrise-to-next-sunrise bounds containing the reference instant. */
    static long[] planetaryDayBounds(TrackerLocation location, long referenceMillis, TimeZone phoneZone) {
        Calendar date = planetaryDateAt(location, referenceMillis, phoneZone);
        List<HourSegment> current = forDate(location, date.get(Calendar.YEAR), date.get(Calendar.MONTH),
                date.get(Calendar.DAY_OF_MONTH), phoneZone);
        Calendar next = (Calendar) date.clone();
        next.add(Calendar.DATE, 1);
        List<HourSegment> tomorrow = forDate(location, next.get(Calendar.YEAR), next.get(Calendar.MONTH),
                next.get(Calendar.DAY_OF_MONTH), phoneZone);
        long sunrise = Long.MAX_VALUE;
        long nextSunrise = Long.MAX_VALUE;
        for (HourSegment segment : current) {
            if (!segment.special && segment.daytime) sunrise = Math.min(sunrise, segment.startMillis);
        }
        for (HourSegment segment : tomorrow) {
            if (!segment.special && segment.daytime) nextSunrise = Math.min(nextSunrise, segment.startMillis);
        }
        return new long[]{sunrise, nextSunrise};
    }

    static HourSegment currentHora(TrackerLocation location, long nowMillis, TimeZone phoneZone) {
        for (HourSegment segment : aroundNow(location, nowMillis, phoneZone)) {
            if (!segment.special && nowMillis >= segment.startMillis && nowMillis < segment.endMillis) return segment;
        }
        return null;
    }

    static HourSegment lastHoraEndingAfter(TrackerLocation location, long nowMillis, TimeZone phoneZone) {
        HourSegment next = null;
        for (HourSegment segment : aroundNow(location, nowMillis, phoneZone)) {
            if (!segment.special && segment.endMillis > nowMillis
                    && (next == null || segment.endMillis < next.endMillis)) next = segment;
        }
        return next;
    }

    static HourSegment nextHoraStartingAt(TrackerLocation location, long boundaryMillis, TimeZone phoneZone) {
        for (HourSegment segment : aroundNow(location, boundaryMillis, phoneZone)) {
            if (!segment.special && segment.startMillis == boundaryMillis) return segment;
        }
        return null;
    }

    static int[] weekdaySlots(int calendarWeekday) {
        int i = weekdayIndex(calendarWeekday);
        return new int[]{RAHU_SLOT[i], GULIKA_SLOT[i], YAMAGANDAM_SLOT[i], 7 - RAHU_SLOT[i]};
    }

    private static PlaceRecord solarPlace(TrackerLocation location, Calendar localNoon, TimeZone phoneZone) {
        long offsetMillis = phoneZone.getOffset(localNoon.getTimeInMillis());
        int offsetMinutes = (int) (offsetMillis / 60_000L);
        char sign = offsetMinutes < 0 ? '-' : '+';
        int absoluteMinutes = Math.abs(offsetMinutes);
        String offset = String.format(java.util.Locale.ROOT, "%c%02d:%02d", sign,
                absoluteMinutes / 60, absoluteMinutes % 60);
        return new PlaceRecord(location.name,
                TrackerLocation.toDdm(location.latitude), location.latitude >= 0,
                TrackerLocation.toDdm(location.longitude), location.longitude >= 0, offset);
    }

    private static void addSpecial(List<HourSegment> periods, String name, long spanStart, long spanEnd,
                                   int slot, boolean day) {
        long duration = spanEnd - spanStart;
        long start = spanStart + (duration * slot) / 8;
        long end = spanStart + (duration * (slot + 1)) / 8;
        periods.add(new HourSegment(name, start, end, day, true));
    }

    private static int firstPlanet(int calendarWeekday) {
        switch (calendarWeekday) {
            case Calendar.SUNDAY: return 3;
            case Calendar.MONDAY: return 6;
            case Calendar.TUESDAY: return 2;
            case Calendar.WEDNESDAY: return 5;
            case Calendar.THURSDAY: return 1;
            case Calendar.FRIDAY: return 4;
            default: return 0;
        }
    }

    private static int weekdayIndex(int calendarWeekday) {
        return calendarWeekday == Calendar.SUNDAY ? 0 : calendarWeekday - Calendar.MONDAY + 1;
    }
}
