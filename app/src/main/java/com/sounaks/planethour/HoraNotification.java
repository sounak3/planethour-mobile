package com.sounaks.planethour;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

final class HoraNotification {
    private static final String CHANNEL_ID = "hora_changes";
    private static final String CHANNEL_NAME = "Hora changes";

    private HoraNotification() {}

    static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription("Alerts when the ruling planetary hour changes");
        channel.enableVibration(true);
        channel.setVibrationPattern(new long[]{0, 250, 120, 250});
        channel.enableLights(true);
        manager.createNotificationChannel(channel);
    }

    static void show(Context context, HourSegment ended) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return;
        createChannel(context);
        Intent open = new Intent(context, MainActivity.class)
                .setAction(HoraAlertReceiver.ACTION_OPEN_PROMPT)
                .setData(Uri.parse("planethour://hora/" + ended.endMillis))
                .putExtra(HoraAlertReceiver.EXTRA_START, ended.startMillis)
                .putExtra(HoraAlertReceiver.EXTRA_END, ended.endMillis)
                .putExtra(HoraAlertReceiver.EXTRA_PLANET, ended.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = (int) (ended.endMillis / 1000L);
        PendingIntent contentIntent = PendingIntent.getActivity(context, requestCode, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context).setPriority(Notification.PRIORITY_HIGH);
        builder.setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("How did the last hour go?")
                .setContentText("- " + formatPeriod(ended))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(contentIntent);
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.notify(7412, builder.build());
    }

    private static String formatPeriod(HourSegment period) {
        SimpleDateFormat format = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        format.setTimeZone(TimeZone.getDefault());
        return PlanetSymbols.symbol(period.name) + " " + period.name.toLowerCase(Locale.getDefault()) + ": "
                + format.format(period.startMillis).toLowerCase(Locale.getDefault()) + " - "
                + format.format(period.endMillis).toLowerCase(Locale.getDefault());
    }

    static void cancel(Context context) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) manager.cancel(7412);
    }
}
