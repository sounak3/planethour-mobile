package com.sounaks.planethour;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.TimeZone;

final class HoraAlarmScheduler {
    private static final int REQUEST_CODE = 7412;

    private HoraAlarmScheduler() {}

    static void scheduleNext(Context context) {
        if (!PlanetHourMonitorService.isEnabled(context)) {
            cancel(context);
            return;
        }
        TrackerLocation location = LocationStore.load(context);
        long now = System.currentTimeMillis();
        HourSegment active = null;
        for (HourSegment segment : HoraEngine.aroundNow(location, now, TimeZone.getDefault())) {
            if (!segment.special && now >= segment.startMillis && now < segment.endMillis) {
                active = segment;
                break;
            }
        }
        if (active == null || active.endMillis <= now) return;

        Intent alarmIntent = new Intent(context, HoraAlertReceiver.class)
                .setAction(HoraAlertReceiver.ACTION_HORA_CHANGE)
                .putExtra(HoraAlertReceiver.EXTRA_START, active.startMillis)
                .putExtra(HoraAlertReceiver.EXTRA_END, active.endMillis)
                .putExtra(HoraAlertReceiver.EXTRA_PLANET, active.name);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, REQUEST_CODE, alarmIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, active.endMillis, pendingIntent);
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, active.endMillis, pendingIntent);
        }
    }

    static void cancel(Context context) {
        Intent alarmIntent = new Intent(context, HoraAlertReceiver.class)
                .setAction(HoraAlertReceiver.ACTION_HORA_CHANGE);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(context, REQUEST_CODE, alarmIntent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pendingIntent == null) return;
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager != null) alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }
}
