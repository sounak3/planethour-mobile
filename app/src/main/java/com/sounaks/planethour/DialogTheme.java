package com.sounaks.planethour;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Color;
import android.widget.Button;
import android.widget.CompoundButton;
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
        View decor = dialog.getWindow() == null ? null : dialog.getWindow().getDecorView();
        styleDatePickerParts(dialog, context, decor);
        if (decor != null) {
            decor.postDelayed(() -> styleDatePickerParts(dialog, context, decor), 60L);
            decor.postDelayed(() -> styleDatePickerParts(dialog, context, decor), 250L);
            decor.postDelayed(() -> styleDatePickerParts(dialog, context, decor), 700L);
            decor.postDelayed(() -> styleDatePickerParts(dialog, context, decor), 1200L);
        }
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

    /** Recolors the currently visible calendar day because framework DatePicker does not expose its accent. */
    static void highlightDateNumber(AlertDialog dialog, Context context, int dayOfMonth) {
        View decor = dialog.getWindow() == null ? null : dialog.getWindow().getDecorView();
        if (decor == null) return;
        Runnable apply = () -> highlightDateNumber(decor, context, dayOfMonth);
        apply.run();
        decor.postDelayed(apply, 80L);
        decor.postDelayed(apply, 260L);
        decor.postDelayed(apply, 700L);
        decor.postDelayed(apply, 1200L);
    }

    private static void highlightDateNumber(View view, Context context, int dayOfMonth) {
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            String value = label.getText() == null ? "" : label.getText().toString().trim();
            if (value.equals(Integer.toString(dayOfMonth))) {
                int accent = ThemeStore.accent(context);
                label.setTextColor(contrast(accent));
                label.setBackground(background(context, accent, accent));
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                highlightDateNumber(group.getChildAt(i), context, dayOfMonth);
            }
        }
    }

    private static void styleDatePickerParts(AlertDialog dialog, Context context, View decor) {
        if (decor == null) return;
        int accent = ThemeStore.accent(context);
        int text = ThemeStore.text(context);
        int surface = ThemeStore.surface(context);
        int border = ThemeStore.border(context);
        int headerId = resourceId(context, "date_picker_header");
        if (headerId != 0) {
            View header = dialog.findViewById(headerId);
            if (header != null) {
                header.setBackgroundColor(accent);
                styleView(header, context, accent, accent, contrast(accent));
            }
        }
        int dayPickerId = resourceId(context, "date_picker_day_picker");
        if (dayPickerId != 0) {
            View dayPicker = dialog.findViewById(dayPickerId);
            if (dayPicker != null) styleView(dayPicker, context, surface, border, text);
        }
        int pagerId = resourceId(context, "day_picker_view_pager");
        if (pagerId != 0) {
            View pager = dialog.findViewById(pagerId);
            if (pager != null) styleView(pager, context, surface, border, text);
        }
        tintSelectedDays(decor, context, accent, text);
        if (headerId != 0) {
            View header = dialog.findViewById(headerId);
            if (header != null) {
                header.setBackgroundColor(accent);
                styleView(header, context, accent, accent, contrast(accent));
            }
        }
    }

    private static void tintSelectedDays(View view, Context context, int accent, int text) {
        if (view instanceof TextView) {
            TextView label = (TextView) view;
            label.setTextColor(text);
            if (label.isSelected() || label.isActivated()) {
                label.setTextColor(contrast(accent));
                label.setBackground(background(context, accent, accent));
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) tintSelectedDays(group.getChildAt(i), context, accent, text);
        }
    }

    private static int resourceId(Context context, String name) {
        int id = context.getResources().getIdentifier(name, "id", "android");
        return id != 0 ? id : context.getResources().getIdentifier(name, "id", context.getPackageName());
    }

    private static int contrast(int color) {
        return (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) > 145000
                ? Color.BLACK : Color.WHITE;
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
        if (view instanceof CompoundButton) {
            CompoundButton control = (CompoundButton) view;
            control.setButtonTintList(new android.content.res.ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{ThemeStore.accent(context), border}));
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
