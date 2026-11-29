package com.sounaks.planethour;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Locale;
import java.util.TimeZone;

public final class PlanetWidgetProvider extends AppWidgetProvider {
    static void updateAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, PlanetWidgetProvider.class))) updateOne(c, id);
        for (int id : m.getAppWidgetIds(new ComponentName(c, PlanetIconWidgetProvider.class))) PlanetIconWidgetProvider.updateOne(c, id);
    }
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) updateOne(c, id); }
    static void updateOne(Context c, int id) {
        HourSegment h = HoraEngine.currentHora(LocationStore.load(c), System.currentTimeMillis(), TimeZone.getDefault());
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_planet_hour);
        int alpha = c.getSharedPreferences("widgets", Context.MODE_PRIVATE).getInt("alpha_" + id, 0);
        v.setInt(R.id.widget_planet_root, "setBackgroundColor", Color.argb(alpha, 42, 36, 31));
        int font = android.graphics.Color.WHITE;
        v.setTextColor(R.id.widget_planet_art, font); v.setTextColor(R.id.widget_planet_name, font); v.setTextColor(R.id.widget_planet_time, font);
        if (h != null) {
            String mode = c.getSharedPreferences("widgets", Context.MODE_PRIVATE).getString("display_" + id, "icons");
            if ("symbols".equals(mode)) {
                v.setTextViewText(R.id.widget_planet_art, PlanetSymbols.symbol(h.name));
                v.setImageViewResource(R.id.widget_planet_image, android.R.color.transparent);
            } else {
                try (java.io.InputStream in = c.getAssets().open("planets/" + h.name.toLowerCase(Locale.ROOT) + ".png")) {
                    Bitmap b = BitmapFactory.decodeStream(in); v.setImageViewBitmap(R.id.widget_planet_image, b);
                } catch (Exception ignored) {}
                v.setTextViewText(R.id.widget_planet_art, "");
            }
            v.setTextViewText(R.id.widget_planet_name, h.name);
            SimpleDateFormat f = new SimpleDateFormat("hh:mm a", Locale.getDefault()); f.setTimeZone(TimeZone.getDefault());
            v.setTextViewText(R.id.widget_planet_time, f.format(h.startMillis).toLowerCase(Locale.getDefault()) + " - " + f.format(h.endMillis).toLowerCase(Locale.getDefault()));
        }
        v.setOnClickPendingIntent(R.id.widget_planet_root, PendingIntent.getActivity(c, id, new android.content.Intent(c, MainActivity.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        AppWidgetManager.getInstance(c).updateAppWidget(id, v);
    }
}
