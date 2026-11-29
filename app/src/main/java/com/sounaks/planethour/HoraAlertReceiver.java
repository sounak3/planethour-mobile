package com.sounaks.planethour;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class HoraAlertReceiver extends BroadcastReceiver {
    static final String ACTION_HORA_CHANGE = "com.sounaks.planethour.action.HORA_CHANGE";
    static final String ACTION_FOREGROUND_PROMPT = "com.sounaks.planethour.action.FOREGROUND_PROMPT";
    static final String ACTION_OPEN_PROMPT = "com.sounaks.planethour.action.OPEN_PROMPT";
    static final String EXTRA_START = "hora_start";
    static final String EXTRA_END = "hora_end";
    static final String EXTRA_PLANET = "hora_planet";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        if (!ACTION_HORA_CHANGE.equals(action)) return;
        if (!PlanetHourMonitorService.isEnabled(context)) return;

        HourSegment ended = fromIntent(intent);
        HoraAlarmScheduler.scheduleNext(context);
        if (MainActivity.isResumed()) {
            Intent prompt = new Intent(ACTION_FOREGROUND_PROMPT)
                    .setPackage(context.getPackageName())
                    .putExtras(intent.getExtras() == null ? android.os.Bundle.EMPTY : intent.getExtras());
            context.sendBroadcast(prompt);
        } else {
            HoraNotification.show(context, ended);
        }
    }

    static HourSegment fromIntent(Intent intent) {
        long start = intent.getLongExtra(EXTRA_START, System.currentTimeMillis() - 60 * 60_000L);
        long end = intent.getLongExtra(EXTRA_END, System.currentTimeMillis());
        String planet = intent.getStringExtra(EXTRA_PLANET);
        if (planet == null || planet.trim().isEmpty()) planet = "Planet";
        return new HourSegment(planet, start, end, false, false);
    }
}
