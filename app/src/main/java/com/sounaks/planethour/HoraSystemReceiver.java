package com.sounaks.planethour;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Restores the next hora alarm after boot, clock, zone, or permission changes. */
public final class HoraSystemReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        HoraAlarmScheduler.scheduleNext(context);
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())
                && PlanetHourMonitorService.isEnabled(context)) {
            PlanetHourMonitorService.start(context);
        }
    }
}
