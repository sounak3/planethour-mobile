package com.sounaks.planethour;

final class HourSegment {
    final String name;
    final long startMillis;
    final long endMillis;
    final boolean daytime;
    final boolean special;

    HourSegment(String name, long startMillis, long endMillis, boolean daytime, boolean special) {
        this.name = name;
        this.startMillis = startMillis;
        this.endMillis = endMillis;
        this.daytime = daytime;
        this.special = special;
    }
}
