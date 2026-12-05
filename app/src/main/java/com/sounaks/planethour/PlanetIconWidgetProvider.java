package com.sounaks.planethour;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.widget.RemoteViews;
import java.util.Locale;
import java.util.TimeZone;

public final class PlanetIconWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { for (int id : ids) updateOne(c, id); }
    static void updateOne(Context c, int id) {
        TrackerLocation location = LocationStore.load(c);
        HourSegment h = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_planet_icon);
        int alpha = c.getSharedPreferences("widgets", Context.MODE_PRIVATE).getInt("alpha_" + id, 0);
        v.setInt(R.id.widget_icon_root, "setBackgroundColor", Color.argb(alpha, 42, 36, 31));
        v.setTextColor(R.id.widget_icon_symbol, android.graphics.Color.WHITE);
        if (h != null) {
            String mode = c.getSharedPreferences("widgets", Context.MODE_PRIVATE).getString("display_" + id, "icons");
            if ("symbols".equals(mode)) v.setTextViewText(R.id.widget_icon_symbol, PlanetSymbols.symbol(h.name));
            else try (java.io.InputStream in = c.getAssets().open("planets/" + h.name.toLowerCase(Locale.ROOT) + ".png")) { v.setImageViewBitmap(R.id.widget_icon_image, BitmapFactory.decodeStream(in)); } catch (Exception ignored) {}
        }
        AppWidgetManager.getInstance(c).updateAppWidget(id, v);
    }
}
