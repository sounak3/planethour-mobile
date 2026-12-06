package com.sounaks.planethour;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.view.View;
import android.view.ViewGroup;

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
        styleView(dialog.getWindow() == null ? null : dialog.getWindow().getDecorView(), context, surface, border, text);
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

    private static void styleView(View view, Context context, int surface, int border, int text) {
        if (view == null) return;
        if (view instanceof EditText) {
            EditText edit = (EditText) view;
            edit.setTextColor(text);
            edit.setHintTextColor(ThemeStore.muted(context));
            edit.setBackground(background(context, surface, border));
            edit.setPadding(dp(context, 10), dp(context, 4), dp(context, 10), dp(context, 4));
        } else if (view instanceof TextView && !(view instanceof Button)) {
            ((TextView) view).setTextColor(text);
        }
        if (view instanceof Spinner) {
            View selected = ((Spinner) view).getSelectedView();
            if (selected instanceof TextView) ((TextView) selected).setTextColor(text);
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                styleView(group.getChildAt(i), context, surface, border, text);
            }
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
