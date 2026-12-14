package com.sounaks.planethour;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.Spinner;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Filterable local score table for all planetary and Hindu periods. */
public final class PlanetScoresActivity extends Activity {
    private static final String[] PLANETS = {"Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon", "Rahu", "Ketu"};
    private static final String[] FILTERS = {"Today", "Yesterday", "Last 3 days", "Last 7 days", "Last 30 days",
            "Last 3 months", "Last 6 months", "Last 9 months", "Last 1 year",
            "This week", "This month", "This year", "Custom..."};
    private final Calendar customFrom = Calendar.getInstance();
    private final Calendar customTo = Calendar.getInstance();
    private Spinner filter;
    private CheckBox normalised;
    private Button fromButton;
    private Button toButton;
    private LinearLayout table;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, dd MMM yy", Locale.getDefault());

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        customFrom.setTimeZone(TimeDisplaySettings.zone(this));
        customTo.setTimeZone(TimeDisplaySettings.zone(this));
        dateFormat.setTimeZone(TimeDisplaySettings.zone(this));
        getWindow().setStatusBarColor(ThemeStore.background(this));
        getWindow().setNavigationBarColor(ThemeStore.background(this));
        buildScreen();
        renderTable();
    }

    private void buildScreen() {
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ThemeStore.background(this));
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                if (android.os.Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets safe = insets.getInsets(
                            android.view.WindowInsets.Type.systemBars()
                                    | android.view.WindowInsets.Type.displayCutout());
                    view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
                } else {
                    view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                            insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                }
                return insets;
            });
        }
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(12), dp(8), dp(12), dp(8));
        header.setBackgroundColor(ThemeStore.surface(this));
        ImageView appIcon = new ImageView(this);
        appIcon.setImageResource(R.mipmap.ic_launcher);
        appIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(42), dp(42));
        iconParams.leftMargin = dp(6);
        iconParams.rightMargin = dp(4);
        header.addView(appIcon, iconParams);
        TextView title = text("PlanetHour", 28, ThemeStore.text(this), true);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-2, -2);
        titleParams.leftMargin = dp(8);
        header.addView(title, titleParams);
        header.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setBackgroundColor(ThemeStore.surface(this));
        controls.setPadding(pad, dp(12), pad, dp(8));
        LinearLayout scoresForRow = new LinearLayout(this);
        scoresForRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView scoresLabel = text("Scores for", 14, ThemeStore.text(this), true);
        scoresLabel.setGravity(Gravity.CENTER_VERTICAL);
        scoresForRow.addView(scoresLabel, new LinearLayout.LayoutParams(dp(92), dp(48)));
        filter = new Spinner(this);
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, FILTERS) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(ThemeStore.text(PlanetScoresActivity.this));
                view.setTextSize(16);
                view.setPadding(dp(12), 0, dp(12), 0);
                return view;
            }
            @Override public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(ThemeStore.text(PlanetScoresActivity.this));
                view.setBackgroundColor(ThemeStore.surface(PlanetScoresActivity.this));
                view.setPadding(dp(12), dp(10), dp(12), dp(10));
                return view;
            }
        };
        filter.setAdapter(filterAdapter);
        filter.setBackground(panelBackground());
        filter.setPopupBackgroundDrawable(panelBackground());
        scoresForRow.addView(filter, new LinearLayout.LayoutParams(0, dp(48), 1));
        normalised = new CheckBox(this);
        normalised.setText("Normalised");
        normalised.setTextColor(ThemeStore.text(this));
        normalised.setGravity(Gravity.CENTER_VERTICAL);
        normalised.setButtonTintList(new android.content.res.ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ThemeStore.accent(this), ThemeStore.border(this)}));
        normalised.setOnCheckedChangeListener((button, checked) -> renderTable());
        scoresForRow.addView(normalised, new LinearLayout.LayoutParams(dp(128), dp(48)));
        controls.addView(scoresForRow);
        LinearLayout dates = new LinearLayout(this);
        dates.setOrientation(LinearLayout.VERTICAL);
        dates.setPadding(0, dp(6), 0, 0);
        LinearLayout fromRow = new LinearLayout(this);
        fromRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView fromLabel = text("From", 14, ThemeStore.text(this), true);
        fromLabel.setGravity(Gravity.CENTER_VERTICAL);
        fromRow.addView(fromLabel, new LinearLayout.LayoutParams(dp(92), dp(48)));
        fromButton = button("From");
        toButton = button("To");
        fromRow.addView(fromButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        dates.addView(fromRow);
        LinearLayout toRow = new LinearLayout(this);
        toRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView toLabel = text("To", 14, ThemeStore.text(this), true);
        toLabel.setGravity(Gravity.CENTER_VERTICAL);
        toRow.addView(toLabel, new LinearLayout.LayoutParams(dp(92), dp(48)));
        toRow.addView(toButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        dates.addView(toRow);
        controls.addView(dates);
        root.addView(controls);
        fromButton.setOnClickListener(v -> pickDate(customFrom, fromButton));
        toButton.setOnClickListener(v -> pickDate(customTo, toButton));
        filter.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                boolean custom = position == FILTERS.length - 1;
                if (!custom) setCustomRangeForChoice(position);
                updateDateButtons();
                renderTable();
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        ScrollView scroll = new ScrollView(this);
        table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setBackgroundColor(ThemeStore.surface(this));
        table.setPadding(pad, dp(8), pad, dp(24));
        scroll.addView(table);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        if (android.os.Build.VERSION.SDK_INT >= 21) root.requestApplyInsets();
        updateDateButtons();
    }

    private void renderTable() {
        if (table == null) return;
        table.removeAllViews();
        int[][] totals;
        int[] times;
        TrackerDatabase db = new TrackerDatabase(this);
        try {
            long[] range = selectedRange();
            totals = db.totalsByPlanet(PLANETS, range[0], range[1]);
            times = db.distinctScoredPeriodsByPlanet(PLANETS, range[0], range[1]);
        } finally { db.close(); }
        int baselineTimes = Integer.MAX_VALUE;
        for (int count : times) if (count > 0) baselineTimes = Math.min(baselineTimes, count);
        boolean useNormalised = normalised != null && normalised.isChecked()
                && baselineTimes != Integer.MAX_VALUE;
        int[] colors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169), Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        TextView tableTitle = text("ALL PLANET SCORES", 16, ThemeStore.text(this), true);
        tableTitle.setGravity(Gravity.CENTER);
        tableTitle.setPadding(0, dp(8), 0, dp(12));
        table.addView(tableTitle, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout header = row();
        header.addView(cell("Planet", 12, ThemeStore.text(this), true, 1.05f, Gravity.START));
        header.addView(cell("Times", 11, ThemeStore.text(this), true, .6f, Gravity.CENTER));
        for (int i = 0; i < TrackerDatabase.LABELS.length; i++) {
            header.addView(cell(TrackerDatabase.LABELS[i], 11, colors[i], true, 1f, Gravity.CENTER));
        }
        table.addView(header);
        for (int p = 0; p < PLANETS.length; p++) {
            final String planet = PLANETS[p];
            LinearLayout line = row();
            line.setBackground(panelBackground(ThemeStore.surface(this), ThemeStore.border(this)));
            line.addView(cell(planet, 14, ThemeStore.text(this), true, 1.05f, Gravity.START));
            line.addView(cell(Integer.toString(times[p]), 14, ThemeStore.text(this), true, .6f, Gravity.CENTER));
            for (int c = 0; c < TrackerDatabase.CATEGORIES.length; c++) {
                String score = useNormalised
                        ? String.format(Locale.ROOT, "%.2f", times[p] == 0 ? 0d
                                : totals[p][c] * (double) baselineTimes / times[p])
                        : Integer.toString(totals[p][c]);
                line.addView(cell(score, 14, colors[c], true, 1f, Gravity.CENTER));
            }
            table.addView(line);
        }
        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        Button clear = button("Clear all");
        clear.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Clear all scores?")
                .setMessage("This removes every recorded score event.")
                .setNegativeButton("Cancel", null).setPositiveButton("Clear all", (d, w) -> {
                    TrackerDatabase db2 = new TrackerDatabase(this);
                    try { db2.clearAll(); } finally { db2.close(); }
                    renderTable();
                }).show());
        actions.addView(clear, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button ok = button("Ok");
        ok.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams okParams = new LinearLayout.LayoutParams(dp(90), dp(48));
        okParams.leftMargin = dp(8);
        actions.addView(ok, okParams);
        LinearLayout.LayoutParams actionsParams = new LinearLayout.LayoutParams(-1, dp(48));
        actionsParams.topMargin = dp(16);
        table.addView(actions, actionsParams);
    }


    private long[] selectedRange() {
        Calendar start = Calendar.getInstance(TimeDisplaySettings.zone(this));
        Calendar end = (Calendar) start.clone();
        int choice = filter == null ? 0 : filter.getSelectedItemPosition();
        if (choice == 1) start.add(Calendar.DATE, -1);
        else if (choice == 2) start.add(Calendar.DATE, -2);
        else if (choice == 3) start.add(Calendar.DATE, -6);
        else if (choice == 4) start.add(Calendar.DATE, -29);
        else if (choice == 5) start.add(Calendar.MONTH, -3);
        else if (choice == 6) start.add(Calendar.MONTH, -6);
        else if (choice == 7) start.add(Calendar.MONTH, -9);
        else if (choice == 8) start.add(Calendar.YEAR, -1);
        else if (choice == 9) { start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY); }
        else if (choice == 10) { start.set(Calendar.DAY_OF_MONTH, 1); }
        else if (choice == 11) { start.set(Calendar.DAY_OF_YEAR, 1); }
        else if (choice == 12) { start = (Calendar) customFrom.clone(); end = (Calendar) customTo.clone(); }
        if (choice != 12) end.setTimeInMillis(start.getTimeInMillis());
        clearTime(start);
        if (choice == 12) { clearTime(end); end.add(Calendar.DATE, 1); }
        else if (choice == 0 || choice == 1) end.add(Calendar.DATE, 1);
        else if (choice == 2) end.add(Calendar.DATE, 3);
        else if (choice == 3) end.add(Calendar.DATE, 7);
        else if (choice == 4) end.add(Calendar.DATE, 30);
        else if (choice == 5) end.add(Calendar.MONTH, 3);
        else if (choice == 6) end.add(Calendar.MONTH, 6);
        else if (choice == 7) end.add(Calendar.MONTH, 9);
        else if (choice == 8) end.add(Calendar.YEAR, 1);
        else if (choice == 9) end.add(Calendar.DATE, 7);
        else if (choice == 10) end.add(Calendar.MONTH, 1);
        else end.add(Calendar.YEAR, 1);
        return new long[]{start.getTimeInMillis() / 1000L, end.getTimeInMillis() / 1000L};
    }

    private void pickDate(Calendar target, Button button) {
        new DatePickerDialog(this, (v, year, month, day) -> {
            target.set(year, month, day);
            filter.setSelection(4);
            updateDateButtons();
            renderTable();
        }, target.get(Calendar.YEAR), target.get(Calendar.MONTH), target.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateButtons() {
        fromButton.setText(dateFormat.format(customFrom.getTime()));
        toButton.setText(dateFormat.format(customTo.getTime()));
        fromButton.setEnabled(true);
        toButton.setEnabled(true);
    }

    private void setCustomRangeForChoice(int choice) {
        Calendar start = Calendar.getInstance(TimeDisplaySettings.zone(this));
        if (choice == 1) start.add(Calendar.DATE, -1);
        else if (choice == 2) start.add(Calendar.DATE, -2);
        else if (choice == 3) start.add(Calendar.DATE, -6);
        else if (choice == 4) start.add(Calendar.DATE, -29);
        else if (choice == 5) start.add(Calendar.MONTH, -3);
        else if (choice == 6) start.add(Calendar.MONTH, -6);
        else if (choice == 7) start.add(Calendar.MONTH, -9);
        else if (choice == 8) start.add(Calendar.YEAR, -1);
        else if (choice == 9) start.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        else if (choice == 10) start.set(Calendar.DAY_OF_MONTH, 1);
        else if (choice == 11) start.set(Calendar.DAY_OF_YEAR, 1);
        clearTime(start);
        customFrom.setTimeInMillis(start.getTimeInMillis());
        customTo.setTimeInMillis(start.getTimeInMillis());
        if (choice == 1) { /* same day */ }
        else if (choice == 2) customTo.add(Calendar.DATE, 2);
        else if (choice == 3) customTo.add(Calendar.DATE, 6);
        else if (choice == 4) customTo.add(Calendar.DATE, 29);
        else if (choice == 5) { customTo.add(Calendar.MONTH, 3); customTo.add(Calendar.DATE, -1); }
        else if (choice == 6) { customTo.add(Calendar.MONTH, 6); customTo.add(Calendar.DATE, -1); }
        else if (choice == 7) { customTo.add(Calendar.MONTH, 9); customTo.add(Calendar.DATE, -1); }
        else if (choice == 8) { customTo.add(Calendar.YEAR, 1); customTo.add(Calendar.DATE, -1); }
        else if (choice == 9) customTo.add(Calendar.DATE, 6);
        else if (choice == 10) { customTo.add(Calendar.MONTH, 1); customTo.add(Calendar.DATE, -1); }
        else if (choice == 11) { customTo.add(Calendar.YEAR, 1); customTo.add(Calendar.DATE, -1); }
        updateDateButtons();
    }

    private static void clearTime(Calendar value) { value.set(Calendar.HOUR_OF_DAY, 0); value.set(Calendar.MINUTE, 0); value.set(Calendar.SECOND, 0); value.set(Calendar.MILLISECOND, 0); }
    private LinearLayout row() { LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setPadding(dp(8), dp(10), dp(8), dp(10)); return row; }
    private TextView cell(String value, float size, int color, boolean bold, float weight, int gravity) { TextView view = text(value, size, color, bold); view.setGravity(gravity | Gravity.CENTER_VERTICAL); view.setTypeface(android.graphics.Typeface.MONOSPACE, bold ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL); return addWeighted(view, weight); }
    private TextView addWeighted(TextView view, float weight) { view.setLayoutParams(new LinearLayout.LayoutParams(0, -2, weight)); return view; }
    private TextView text(String value, float size, int color, boolean bold) { TextView view = new TextView(this); view.setText(value); view.setTextSize(size); view.setTextColor(color); if (bold) view.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD); return view; }
    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(ThemeStore.text(this));
        button.setBackgroundTintList(null);
        button.setPadding(dp(8), dp(4), dp(8), dp(4));
        button.setBackground(panelBackground());
        return button;
    }
    private GradientDrawable panelBackground() { return panelBackground(ThemeStore.surface(this), ThemeStore.border(this)); }
    private GradientDrawable panelBackground(int fill, int stroke) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        background.setCornerRadius(dp(5));
        background.setStroke(dp(1), stroke);
        return background;
    }
    private int dp(int value) { return (int) (value * getResources().getDisplayMetrics().density + .5f); }
}
