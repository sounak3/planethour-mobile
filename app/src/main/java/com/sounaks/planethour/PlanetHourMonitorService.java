package com.sounaks.planethour;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;

/** Keeps a user-visible current-hora status and the next boundary monitor running. */
public final class PlanetHourMonitorService extends Service {
    private static final String CHANNEL_ID = "current_hora_status";
    private static final int NOTIFICATION_ID = 7413;
    private static final long MAX_REFRESH_DELAY_MILLIS = 60_000L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            updateNotification();
            handler.postDelayed(this, nextRefreshDelayMillis());
        }
    };

    static void start(Context context) {
        Intent intent = new Intent(context, PlanetHourMonitorService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent);
        else context.startService(intent);
    }

    static boolean isEnabled(Context context) {
        return context.getSharedPreferences("permissions", Context.MODE_PRIVATE)
                .getBoolean("monitoring_enabled", false);
    }

    static void stop(Context context) {
        context.getSharedPreferences("permissions", Context.MODE_PRIVATE).edit()
                .putBoolean("monitoring_enabled", false).apply();
        HoraAlarmScheduler.cancel(context);
        HoraNotification.cancel(context);
        context.stopService(new Intent(context, PlanetHourMonitorService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createChannel();
        Notification initial = buildNotification(new StatusLines("Updating current hora…", "", 0));
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION_ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTIFICATION_ID, initial);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        handler.removeCallbacks(refresh);
        handler.post(refresh);
        return START_STICKY;
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) return;
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID, "Current planetary hour",
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Persistent current hora and overlapping kaal status");
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification(StatusLines status) {
        Intent open = new Intent(this, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, NOTIFICATION_ID, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID) : new Notification.Builder(this);
        builder.setSmallIcon(status.iconRes == 0 ? android.R.drawable.ic_lock_idle_alarm : status.iconRes)
                .setContentTitle("PlanetHour")
                .setContentText(StatusBarPreference.isEnabled(this)
                        ? status.horaLine + (status.kaalLine.isEmpty() ? "" : " · " + status.kaalLine)
                        : "PlanetHour alerts active")
                .setCategory(Notification.CATEGORY_SERVICE)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setContentIntent(contentIntent);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            RemoteViews compact = new RemoteViews(getPackageName(), R.layout.notification_hora_status);
            compact.setTextViewText(R.id.hora_status_hora, StatusBarPreference.isEnabled(this) ? status.horaLine : "PlanetHour alerts active");
            compact.setTextViewText(R.id.hora_status_kaal, StatusBarPreference.isEnabled(this) ? status.kaalLine : "");
            compact.setViewVisibility(R.id.hora_status_kaal,
                    status.kaalLine.isEmpty() ? View.GONE : View.VISIBLE);
            builder.setCustomContentView(compact)
                    .setStyle(new Notification.DecoratedCustomViewStyle());
        }
        return builder.build();
    }

    private void updateNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) manager.notify(NOTIFICATION_ID, buildNotification(currentStatusLines()));
        TrackerWidgetProvider.updateAll(this);
    }

    private StatusLines currentStatusLines() {
        long now = System.currentTimeMillis();
        try {
            HourSegment currentHora = null;
            for (HourSegment period : HoraEngine.aroundNow(LocationStore.load(this), now, TimeZone.getDefault())) {
                if (now < period.startMillis || now >= period.endMillis) continue;
                if (!period.special && currentHora == null) currentHora = period;
            }
            String horaLine = currentHora == null ? "Current hora unavailable" : formatPeriod(currentHora);
            return new StatusLines(horaLine, "", currentHora == null ? 0 : iconFor(currentHora.name));
        } catch (RuntimeException error) {
            return new StatusLines("Current hora unavailable", "", 0);
        }
    }

    private int iconFor(String name) {
        String key = name.toLowerCase(Locale.ROOT);
        if (key.startsWith("saturn")) return R.drawable.status_saturn;
        if (key.startsWith("jupiter")) return R.drawable.status_jupiter;
        if (key.startsWith("mars")) return R.drawable.status_mars;
        if (key.startsWith("sun")) return R.drawable.status_sun;
        if (key.startsWith("venus")) return R.drawable.status_venus;
        if (key.startsWith("mercury")) return R.drawable.status_mercury;
        if (key.startsWith("moon")) return R.drawable.status_moon;
        if (key.startsWith("rahu")) return R.drawable.status_rahu;
        if (key.startsWith("ketu")) return R.drawable.status_ketu;
        return 0;
    }

    private String formatPeriod(HourSegment period) {
        return PlanetSymbols.symbol(period.name) + " " + period.name + ": "
                + formatTime(period.startMillis) + " - " + formatTime(period.endMillis);
    }

    private long nextRefreshDelayMillis() {
        long now = System.currentTimeMillis();
        long nextBoundary = now + MAX_REFRESH_DELAY_MILLIS;
        try {
            for (HourSegment period : HoraEngine.aroundNow(LocationStore.load(this), now, TimeZone.getDefault())) {
                if (period.startMillis > now) nextBoundary = Math.min(nextBoundary, period.startMillis);
                if (period.endMillis > now) nextBoundary = Math.min(nextBoundary, period.endMillis);
            }
        } catch (RuntimeException ignored) {}
        return Math.max(1_000L, Math.min(MAX_REFRESH_DELAY_MILLIS, nextBoundary - now + 250L));
    }

    private String formatTime(long millis) {
        SimpleDateFormat format = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        format.setTimeZone(TimeZone.getDefault());
        return format.format(millis).toLowerCase(Locale.getDefault());
    }

    private static final class StatusLines {
        final String horaLine;
        final String kaalLine;
        final int iconRes;

        StatusLines(String horaLine, String kaalLine, int iconRes) {
            this.horaLine = horaLine;
            this.kaalLine = kaalLine;
            this.iconRes = iconRes;
        }
    }
}
