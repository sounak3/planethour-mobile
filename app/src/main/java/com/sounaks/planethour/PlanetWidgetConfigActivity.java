package com.sounaks.planethour;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;

/** First-run/configuration choice for the planet display widgets. */
public final class PlanetWidgetConfigActivity extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        int id = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        new AlertDialog.Builder(this).setTitle("Planet display")
                .setItems(new String[]{"Planet icon", "Planet symbol"}, (d, which) -> chooseOpacity(id, which == 0 ? "icons" : "symbols"))
                .setOnCancelListener(d -> finish()).show();
    }

    private void chooseOpacity(int id, String mode) {
        new AlertDialog.Builder(this).setTitle("Widget background")
                .setItems(new String[]{"Transparent", "25%", "50%", "75%", "Opaque"}, (d, which) -> {
                    int alpha = new int[]{0, 64, 128, 192, 255}[which];
                    getSharedPreferences("widgets", MODE_PRIVATE).edit()
                            .putString("display_" + id, mode).putInt("alpha_" + id, alpha).apply();
                    Intent result = new Intent();
                    result.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
                    setResult(RESULT_OK, result);
                    PlanetWidgetProvider.updateOne(this, id);
                    PlanetIconWidgetProvider.updateOne(this, id);
                    finish();
                }).setOnCancelListener(d -> finish()).show();
    }
}
