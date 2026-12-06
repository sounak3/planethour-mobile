package com.sounaks.planethour;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.TextView;

/** Shared palette styling for dialogs and their standard action buttons. */
final class DialogTheme {
    private DialogTheme() {}

    static void show(Context context, AlertDialog dialog) {
        dialog.show();
        int surface = ThemeStore.surface(context);
        int border = ThemeStore.border(context);
        int text = ThemeStore.text(context);
        int accent = ThemeStore.accent(context);
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(background(context, surface, border));
        int titleId = context.getResources().getIdentifier("alertTitle", "id", "android");
        TextView title = titleId == 0 ? null : dialog.findViewById(titleId);
        if (title != null) title.setTextColor(text);
        TextView message = dialog.findViewById(android.R.id.message);
        if (message != null) message.setTextColor(text);
        int[] ids = {AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE, AlertDialog.BUTTON_NEUTRAL};
        for (int id : ids) {
            Button action = dialog.getButton(id);
            if (action == null) continue;
            action.setTextColor(accent);
            action.setAllCaps(true);
            action.setBackground(background(context, surface, border));
            action.setMinHeight(dp(context, 40));
        }
    }

    private static GradientDrawable background(Context context, int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(context, 4));
        drawable.setStroke(dp(context, 1), stroke);
        return drawable;
    }

    private static int dp(Context context, float value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + .5f);
    }
}
