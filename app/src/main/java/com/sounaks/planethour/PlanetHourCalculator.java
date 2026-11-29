package com.sounaks.planethour;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Android-side adaptation of the desktop app's planetary-hour sequence. */
final class PlanetHourCalculator {
    private static final String[] CHALDEAN = {"Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"};
    private static final String[] SPECIAL = {"Rahu", "Gulika", "Yamagandam"};
    private static final double[] RAHU = {.875, .125, .75, .5, .625, .375, .25};
    private static final double[] GULIKA = {.75, .625, .5, .375, .25, .125, 0};
    private static final double[] YAMAGANDAM = {.5, .375, .25, .125, 0, .75, .625};

    private PlanetHourCalculator() {}

    static List<HourSegment> calculate(PlaceRecord place, Date selectedDate) {
        Calendar day = Calendar.getInstance(place.getTimezone());
        day.setTime(selectedDate);
        long selectedTime = day.getTimeInMillis();
        Date date = day.getTime();
        long midnight = place.get12amTime(date);
        long sunrise = place.getRiseOrSetTime(date, true);
        if (selectedTime >= midnight && selectedTime < sunrise) {
            day.add(Calendar.DATE, -1);
        }

        int dayNumber;
        int firstPlanet;
        switch (day.get(Calendar.DAY_OF_WEEK)) {
            case Calendar.SUNDAY -> { dayNumber = 0; firstPlanet = 3; }
            case Calendar.MONDAY -> { dayNumber = 1; firstPlanet = 6; }
            case Calendar.TUESDAY -> { dayNumber = 2; firstPlanet = 2; }
            case Calendar.WEDNESDAY -> { dayNumber = 3; firstPlanet = 5; }
            case Calendar.THURSDAY -> { dayNumber = 4; firstPlanet = 1; }
            case Calendar.FRIDAY -> { dayNumber = 5; firstPlanet = 4; }
            default -> { dayNumber = 6; firstPlanet = 0; }
        }

        Date calculationDate = day.getTime();
        long rise = place.getRiseOrSetTime(calculationDate, true);
        long set = place.getRiseOrSetTime(calculationDate, false);
        long tomorrowRise = place.getNextDayRiseOrSetTime(calculationDate, true);
        long dayDuration = set - rise;
        long nightDuration = tomorrowRise - set;
        List<HourSegment> result = new ArrayList<>(30);

        int planet = firstPlanet;
        long cursor = rise;
        long length = dayDuration / 12;
        for (int i = 0; i < 12; i++) {
            long end = i == 11 ? set : cursor + length;
            result.add(new HourSegment(CHALDEAN[planet], cursor, end, true, false));
            cursor = end;
            planet = (planet + 1) % CHALDEAN.length;
        }

        cursor = set;
        length = nightDuration / 12;
        for (int i = 0; i < 12; i++) {
            long end = i == 11 ? tomorrowRise : cursor + length;
            result.add(new HourSegment(CHALDEAN[planet], cursor, end, false, false));
            cursor = end;
            planet = (planet + 1) % CHALDEAN.length;
        }

        double[][] sequences = {RAHU, GULIKA, YAMAGANDAM};
        for (int type = 0; type < sequences.length; type++) {
            long specialLength = dayDuration / 8;
            long start = rise + (long) Math.floor(dayDuration * sequences[type][dayNumber]);
            result.add(new HourSegment(SPECIAL[type], start, start + specialLength, true, true));

            specialLength = nightDuration / 8;
            double fraction = sequences[type][dayNumber];
            start = set + (long) Math.floor(nightDuration * (1 - fraction) - specialLength);
            result.add(new HourSegment(SPECIAL[type], start, start + specialLength, false, true));
        }

        Collections.sort(result, new java.util.Comparator<HourSegment>() {
            @Override
            public int compare(HourSegment left, HourSegment right) {
                return Long.compare(left.startMillis, right.startMillis);
            }
        });
        return result;
    }
}
