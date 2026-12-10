package com.sounaks.planethour;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;
import android.view.inputmethod.EditorInfo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Today view, location entry, hora prompt, and local counter history. */
public final class MainActivity extends Activity {
    private static final String[] PLANETS = {"Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon"};
    private int BACKGROUND;
    private int SURFACE;
    private int TEXT;
    private int MUTED;
    private int ACCENT;
    private int BORDER;
    private int SELECTED_ROW;
    private static final int REQUEST_NOTIFICATIONS = 912;
    private static final int REQUEST_EXACT_ALARM = 913;
    private static final int REQUEST_BATTERY_OPTIMIZATION = 914;
    private static final long DOUBLE_TAP_MS = 350L;
    private static final ExecutorService GEOCODER_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "PlanetHour-Geocoder");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile boolean resumed;

    private final List<PlaceChoice> places = new ArrayList<>();
    private final Map<String, Bitmap> planetIcons = new HashMap<>();
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Handler tapHandler = new Handler(Looper.getMainLooper());
    private final Map<String, Integer> stagedTotals = new HashMap<>();
    private final Map<String, Integer> promptBaseTotals = new HashMap<>();
    private final Map<String, Button> stagedButtons = new HashMap<>();
    private final Map<String, PendingPopupTap> pendingPopupTaps = new HashMap<>();
    private final List<StagedEvent> stagedEvents = new ArrayList<>();
    private static long lastPromptedEndMillis;

    private TrackerLocation location;
    private Calendar selectedDay;
    private HourSegment observedHora;
    private ScrollView scrollContainer;
    private LinearLayout content;
    private LinearLayout counterRow;
    private TextView countersTitle;
    private Button placeButton;
    private Button dateButton;
    private View previousDateButton;
    private View nextDateButton;
    private TextView dayPlanetLabel;
    private TextView nextSunriseTimeLabel;
    private TextView sunriseLabel;
    private TextView sunsetLabel;
    private Button menuButton;
    private AlertDialog horaDialog;
    private View activeHoraRow;
    private int scheduleRenderVersion;
    private boolean initialSchedulePositioned;
    private boolean foregroundReceiverRegistered;
    private boolean showingCurrentPlanetaryDay = true;
    private boolean launchScreensaverAfterAccessSetup;
    private String planetDisplayMode;

    private final Runnable clockRefresh = new Runnable() {
        @Override public void run() {
            updateAutomaticPlanetaryDate();
            handleForegroundHoraChange();
            renderHours();
            clockHandler.postDelayed(this, 30_000L);
        }
    };

    private final BroadcastReceiver foregroundPromptReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            showHoraPrompt(HoraAlertReceiver.fromIntent(intent));
        }
    };

    static boolean isResumed() { return resumed; }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        BACKGROUND = ThemeStore.background(this);
        SURFACE = ThemeStore.surface(this);
        TEXT = ThemeStore.text(this);
        MUTED = ThemeStore.muted(this);
        ACCENT = ThemeStore.accent(this);
        BORDER = ThemeStore.border(this);
        SELECTED_ROW = ThemeStore.selectedRow(this);
        boolean launchDefaultScreensaver = state == null
                && !HoraAlertReceiver.ACTION_OPEN_PROMPT.equals(getIntent().getAction())
                && StartupScreenPreference.isScreensaver(this);
        launchScreensaverAfterAccessSetup = launchDefaultScreensaver;
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        location = LocationStore.load(this);
        selectedDay = HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), location.zone());
        loadPlaces();
        installLauncherShortcutIfNeeded();
        planetDisplayMode = ThemeStore.displayMode(this);
        buildScreen();
        observedHora = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        renderHours();
        HoraNotification.createChannel(this);
        handleActivityIntent(getIntent());
        if (!HoraAlertReceiver.ACTION_OPEN_PROMPT.equals(getIntent().getAction())
                && !getSharedPreferences("permissions", MODE_PRIVATE).getBoolean("first_run_rationale_seen", false)) {
            showAlertAccessRationale(true);
        } else if (launchDefaultScreensaver) {
            startActivity(new Intent(this, ScreensaverActivity.class));
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleActivityIntent(intent);
    }

    private void handleActivityIntent(Intent intent) {
        if (intent != null) openPromptFromIntent(intent);
    }

    @Override
    @android.annotation.SuppressLint("UnspecifiedRegisterReceiverFlag")
    protected void onResume() {
        super.onResume();
        resumed = true;
        if (showingCurrentPlanetaryDay) initialSchedulePositioned = false;
        IntentFilter filter = new IntentFilter(HoraAlertReceiver.ACTION_FOREGROUND_PROMPT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(foregroundPromptReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(foregroundPromptReceiver, filter);
        }
        foregroundReceiverRegistered = true;
        HoraAlarmScheduler.scheduleNext(this);
        if (getSharedPreferences("permissions", MODE_PRIVATE).getBoolean("monitoring_enabled", false)) {
            PlanetHourMonitorService.start(this);
        }
        clockHandler.removeCallbacks(clockRefresh);
        clockHandler.post(clockRefresh);
    }

    @Override
    protected void onPause() {
        resumed = false;
        clockHandler.removeCallbacks(clockRefresh);
        if (foregroundReceiverRegistered) {
            unregisterReceiver(foregroundPromptReceiver);
            foregroundReceiverRegistered = false;
        }
        super.onPause();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_EXACT_ALARM) {
            HoraAlarmScheduler.scheduleNext(this);
            requestBatteryOptimizationAccess();
        } else if (requestCode == REQUEST_BATTERY_OPTIMIZATION) {
            finishAlertAccessSetup();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) requestExactAlarmAccess();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);
        if (Build.VERSION.SDK_INT >= 21) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                if (Build.VERSION.SDK_INT >= 30) {
                    android.graphics.Insets safeInsets = insets.getInsets(
                            android.view.WindowInsets.Type.systemBars()
                                    | android.view.WindowInsets.Type.displayCutout());
                    view.setPadding(safeInsets.left, safeInsets.top, safeInsets.right, safeInsets.bottom);
                } else {
                    view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                            insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                }
                return insets;
            });
        }
        LinearLayout fixedContent = new LinearLayout(this);
        fixedContent.setOrientation(LinearLayout.VERTICAL);
        fixedContent.setBackgroundColor(SURFACE);
        fixedContent.setPadding(dp(20), dp(20), dp(20), 0);
        root.addView(fixedContent, params(-1, -2));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        menuButton = button("\u2630");
        menuButton.setTextSize(23);
        menuButton.setContentDescription("Open menu");
        header.addView(menuButton, params(dp(48), dp(48)));
        TextView title = text("PlanetHour", 28, TEXT, true);
        LinearLayout.LayoutParams titleParams = params(-2, -2);
        titleParams.leftMargin = dp(8);
        header.addView(title, titleParams);
        Space headerSpacer = new Space(this);
        header.addView(headerSpacer, new LinearLayout.LayoutParams(0, 1, 1));
        ImageButton screensaverIcon = new ImageButton(this);
        screensaverIcon.setImageResource(R.mipmap.ic_launcher);
        screensaverIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        GradientDrawable iconBackground = new GradientDrawable();
        iconBackground.setColor(SURFACE);
        iconBackground.setCornerRadius(dp(5));
        iconBackground.setStroke(dp(1), BORDER);
        screensaverIcon.setBackground(iconBackground);
        screensaverIcon.setContentDescription("Open screensaver mode");
        screensaverIcon.setOnClickListener(v -> startActivity(new Intent(this, ScreensaverActivity.class)));
        header.addView(screensaverIcon, params(dp(48), dp(48)));
        LinearLayout.LayoutParams headerParams = params(-1, -2);
        headerParams.bottomMargin = dp(14);
        fixedContent.addView(header, headerParams);
        menuButton.setOnClickListener(this::showMainMenu);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        placeButton = button(location.name);
        placeButton.setSingleLine(false);
        placeButton.setMaxLines(2);
        dateButton = button("Today");
        dateButton.setSingleLine(false);
        dateButton.setMaxLines(2);
        final int selectorHeight = dp(58);
        controls.addView(placeButton, new LinearLayout.LayoutParams(0, selectorHeight, 1f));
        LinearLayout dateControls = new LinearLayout(this);
        dateControls.setOrientation(LinearLayout.HORIZONTAL);
        dateControls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(0, selectorHeight, 1.35f);
        dateParams.leftMargin = dp(8);
        previousDateButton = dateArrow("‹");
        dateControls.addView(previousDateButton, params(dp(34), selectorHeight));
        dateControls.addView(dateButton, new LinearLayout.LayoutParams(0, selectorHeight, 1f));
        nextDateButton = dateArrow("›");
        dateControls.addView(nextDateButton, params(dp(34), selectorHeight));
        controls.addView(dateControls, dateParams);
        fixedContent.addView(controls);
        placeButton.setOnClickListener(v -> showLocationOptions());
        dateButton.setOnClickListener(v -> showDatePicker());
        previousDateButton.setOnClickListener(v -> { systemButtonFeedback(v); rollDate(-1); });
        nextDateButton.setOnClickListener(v -> { systemButtonFeedback(v); rollDate(1); });

        LinearLayout sunTimesRow = new LinearLayout(this);
        sunTimesRow.setOrientation(LinearLayout.HORIZONTAL);
        sunTimesRow.setBackgroundColor(SURFACE);
        sunTimesRow.setGravity(Gravity.CENTER_VERTICAL);
        sunriseLabel = text("Sunrise  —", 14, MUTED, false);
        sunriseLabel.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        sunriseLabel.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        sunsetLabel = text("Sunset  —", 14, MUTED, false);
        sunsetLabel.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        sunsetLabel.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        sunTimesRow.addView(sunriseLabel, new LinearLayout.LayoutParams(0, -2, 1));
        sunTimesRow.addView(sunsetLabel, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams sunTimesParams = params(-1, -2);
        sunTimesParams.topMargin = dp(12);
        fixedContent.addView(sunTimesRow, sunTimesParams);

        countersTitle = text("YOUR PLANET HOUR SCORE", 12, MUTED, true);
        countersTitle.setLetterSpacing(.12f);
        LinearLayout.LayoutParams countersTitleParams = params(-1, -2);
        countersTitleParams.topMargin = dp(12);
        countersTitleParams.bottomMargin = dp(7);
        fixedContent.addView(countersTitle, countersTitleParams);
        counterRow = new LinearLayout(this);
        counterRow.setOrientation(LinearLayout.HORIZONTAL);
        fixedContent.addView(counterRow, params(-1, dp(52)));

        LinearLayout daySummaryRow = new LinearLayout(this);
        daySummaryRow.setOrientation(LinearLayout.HORIZONTAL);
        daySummaryRow.setBackgroundColor(SURFACE);
        daySummaryRow.setGravity(Gravity.CENTER_VERTICAL);
        dayPlanetLabel = text("DAY PLANET - —", 12, MUTED, true);
        dayPlanetLabel.setLetterSpacing(.12f);
        dayPlanetLabel.setSingleLine(true);
        dayPlanetLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        daySummaryRow.addView(dayPlanetLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout sunriseSummary = new LinearLayout(this);
        sunriseSummary.setOrientation(LinearLayout.HORIZONTAL);
        sunriseSummary.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView sunrisePrefix = text("NEXT SUNRISE:", 12, MUTED, false);
        sunriseSummary.addView(sunrisePrefix, params(-2, -2));
        nextSunriseTimeLabel = text("—", 12, MUTED, false);
        nextSunriseTimeLabel.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        LinearLayout.LayoutParams nextSunriseParams = params(-2, -2);
        nextSunriseParams.leftMargin = dp(3);
        sunriseSummary.addView(nextSunriseTimeLabel, nextSunriseParams);
        daySummaryRow.addView(sunriseSummary, params(-2, -2));
        LinearLayout.LayoutParams dayPlanetParams = params(-1, -2);
        dayPlanetParams.topMargin = dp(10);
        dayPlanetParams.bottomMargin = dp(6);
        fixedContent.addView(daySummaryRow, dayPlanetParams);
        View summaryDivider = new View(this);
        summaryDivider.setBackgroundColor(BORDER);
        LinearLayout.LayoutParams dividerParams = params(-1, dp(1));
        dividerParams.bottomMargin = dp(5);
        fixedContent.addView(summaryDivider, dividerParams);

        scrollContainer = new ScrollView(this);
        scrollContainer.setFillViewport(false);
        scrollContainer.setBackgroundColor(BACKGROUND);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(12), dp(20), dp(28));
        scrollContainer.addView(content);
        root.addView(scrollContainer, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 21) root.requestApplyInsets();
    }

    private void showMainMenu(View anchor) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(8), dp(8), dp(8));
        // Keep the hamburger popup on the platform's default light menu surface.
        panel.setBackgroundColor(ThemeStore.popupBackground(this));
        AlertDialog[] holder = new AlertDialog[1];
        addMenuRow(panel, "Screensaver mode", false, false, () -> startActivity(new Intent(this, ScreensaverActivity.class)), holder);
        addMenuRow(panel, "Start in this screen", !StartupScreenPreference.isScreensaver(this), true, () -> {
            StartupScreenPreference.select(this, false);
            Toast.makeText(this, "PlanetHour will open in the main list", Toast.LENGTH_SHORT).show();
        }, holder);
        addMenuRow(panel, "PlanetHour alerts", PlanetHourMonitorService.isEnabled(this), true, () -> {
            if (PlanetHourMonitorService.isEnabled(this)) {
                PlanetHourMonitorService.stop(this);
                Toast.makeText(this, "PlanetHour alerts disabled", Toast.LENGTH_SHORT).show();
            } else enableAlerts();
        }, holder);
        addMenuRow(panel, "Show hora in status bar", StatusBarPreference.isEnabled(this), true, () -> {
            StatusBarPreference.setEnabled(this, !StatusBarPreference.isEnabled(this));
            Toast.makeText(this, StatusBarPreference.isEnabled(this) ? "Status-bar hora enabled" : "Status-bar hora disabled", Toast.LENGTH_SHORT).show();
        }, holder);
        addMenuRow(panel, "Themes", false, false, this::showThemeMenu, holder);
        addMenuRow(panel, "All planet scores", false, false, () -> startActivity(new Intent(this, PlanetScoresActivity.class)), holder);
        addMenuRow(panel, "Zodiac options", false, false, this::showZodiacMenu, holder);
        addMenuRow(panel, "Help", false, false, () -> startActivity(new Intent(this, HelpActivity.class)), holder);
        addMenuRow(panel, "Time options", false, false, this::showTimeOptions, holder);
        addMenuRow(panel, "Score Options", false, false, this::showScoreOptions, holder);
        addMenuRow(panel, "Exit PlanetHour", false, false, this::finishAffinity, holder);
        holder[0] = new AlertDialog.Builder(this).setView(panel).create();
        holder[0].show();
    }

    private void addMenuRow(LinearLayout panel, String label, boolean checked, boolean checkable,
                            Runnable action, AlertDialog[] holder) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), 0, dp(4), 0);
        TextView title = text(label, 16, ThemeStore.popupText(this), false);
        title.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(title, new LinearLayout.LayoutParams(0, dp(52), 1));
        if (checkable) {
            android.widget.CheckBox check = new android.widget.CheckBox(this);
            check.setChecked(checked);
            check.setClickable(false);
            check.setButtonTintList(new android.content.res.ColorStateList(
                    new int[][]{{android.R.attr.state_checked}, {}},
                    new int[]{ACCENT, BORDER}));
            row.addView(check, params(dp(48), dp(52)));
        }
        row.setOnClickListener(view -> {
            action.run();
            if (holder[0] != null && holder[0].isShowing()) holder[0].dismiss();
        });
        panel.addView(row, params(-1, dp(52)));
    }

    private void showTimeOptions() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(4), dp(16), dp(4));
        panel.setBackgroundColor(SURFACE);
        android.widget.RadioGroup clocks = new android.widget.RadioGroup(this);
        android.widget.RadioButton twelve = new android.widget.RadioButton(this);
        twelve.setText("12-hour clock (am/pm)");
        twelve.setTextColor(TEXT);
        android.widget.RadioButton twentyFour = new android.widget.RadioButton(this);
        twentyFour.setText("24-hour clock");
        twentyFour.setTextColor(TEXT);
        clocks.addView(twelve, params(-1, dp(44)));
        clocks.addView(twentyFour, params(-1, dp(44)));
        // Radio buttons need stable ids when checked programmatically.
        twelve.setId(View.generateViewId());
        twentyFour.setId(View.generateViewId());
        clocks.check(TimeDisplaySettings.is24Hour(this) ? twentyFour.getId() : twelve.getId());
        panel.addView(clocks, params(-1, -2));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Time options").setView(panel)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (ignored, which) -> {
                    TimeDisplaySettings.set24Hour(this, clocks.getCheckedRadioButtonId() == twentyFour.getId());
                    renderHours();
                }).create();
        showThemedDialog(dialog);
    }

    private void showScoreOptions() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(4), dp(16), dp(4));
        panel.setBackgroundColor(SURFACE);

        TextView defaultTitle = text("Auto fill planet feedback first time", 14, TEXT, true);
        defaultTitle.setPadding(0, dp(4), 0, dp(2));
        panel.addView(defaultTitle, params(-1, dp(32)));
        android.widget.RadioGroup defaultGroup = new android.widget.RadioGroup(this);
        android.widget.RadioButton negative = new android.widget.RadioButton(this);
        negative.setText("Negative (−1)");
        negative.setTextColor(TEXT);
        negative.setId(View.generateViewId());
        android.widget.RadioButton positive = new android.widget.RadioButton(this);
        positive.setText("Positive (+1)");
        positive.setTextColor(TEXT);
        positive.setId(View.generateViewId());
        defaultGroup.addView(negative, params(-1, dp(42)));
        defaultGroup.addView(positive, params(-1, dp(42)));
        defaultGroup.check(ScoreSettings.defaultDelta(this) < 0 ? negative.getId() : positive.getId());
        panel.addView(defaultGroup, params(-1, -2));

        TextView maxTitle = text("Maximum score change allowed upto", 14, TEXT, true);
        maxTitle.setPadding(0, dp(10), 0, dp(2));
        panel.addView(maxTitle, params(-1, dp(32)));
        android.widget.RadioGroup maxGroup = new android.widget.RadioGroup(this);
        android.widget.RadioButton one = scoreRadio("± 1");
        android.widget.RadioButton two = scoreRadio("± 2");
        android.widget.RadioButton three = scoreRadio("± 3");
        maxGroup.addView(one, params(-1, dp(42)));
        maxGroup.addView(two, params(-1, dp(42)));
        maxGroup.addView(three, params(-1, dp(42)));
        int max = ScoreSettings.maxChange(this);
        maxGroup.check(max == 2 ? two.getId() : max == 3 ? three.getId() : one.getId());
        panel.addView(maxGroup, params(-1, -2));

        android.widget.CheckBox noZero = new android.widget.CheckBox(this);
        noZero.setText("Don't allow zero scores");
        noZero.setTextColor(TEXT);
        noZero.setChecked(ScoreSettings.disallowZero(this));
        panel.addView(noZero, params(-1, dp(48)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Score Options").setView(panel)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (ignored, which) -> {
                    int defaultDelta = defaultGroup.getCheckedRadioButtonId() == positive.getId() ? 1 : -1;
                    int maxChange = maxGroup.getCheckedRadioButtonId() == two.getId() ? 2
                            : maxGroup.getCheckedRadioButtonId() == three.getId() ? 3 : 1;
                    ScoreSettings.save(this, defaultDelta, maxChange, noZero.isChecked());
                }).create();
        showThemedDialog(dialog);
    }

    private android.widget.RadioButton scoreRadio(String label) {
        android.widget.RadioButton radio = new android.widget.RadioButton(this);
        radio.setText(label);
        radio.setTextColor(TEXT);
        radio.setId(View.generateViewId());
        return radio;
    }

    private void showZodiacMenu() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(4), dp(14), dp(4));
        panel.setBackgroundColor(SURFACE);
        android.widget.CheckBox enabled = new android.widget.CheckBox(this);
        enabled.setText("Use Zodiac");
        enabled.setTextColor(TEXT);
        enabled.setChecked(ZodiacSettings.enabled(this));
        panel.addView(enabled, params(-1, dp(48)));
        TextView label = text("Tropical or Sidereal astrology", 14, TEXT, true);
        label.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(label, params(-1, dp(32)));
        android.widget.Spinner spinner = new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> ayanamsaAdapter = new android.widget.ArrayAdapter<String>(this, android.R.layout.simple_spinner_dropdown_item, ZodiacSettings.AYANAMSA_NAMES) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(TEXT); view.setTextSize(15); view.setGravity(Gravity.CENTER_VERTICAL); view.setPadding(dp(12), 0, dp(12), 0);
                return view;
            }
            @Override public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(TEXT); view.setBackgroundColor(SURFACE); view.setPadding(dp(12), dp(10), dp(12), dp(10));
                return view;
            }
        };
        spinner.setAdapter(ayanamsaAdapter);
        spinner.setBackground(button("Ayanamsa").getBackground());
        spinner.setPopupBackgroundDrawable(panelBackgroundDrawable(SURFACE, BORDER));
        spinner.setSelection(ZodiacSettings.ayanamsa(this));
        panel.addView(spinner, params(-1, dp(48)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Zodiac options").setView(panel)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (d, w) -> {
                    ZodiacSettings.setEnabled(this, enabled.isChecked());
                    ZodiacSettings.setAyanamsa(this, spinner.getSelectedItemPosition());
                    renderHours();
                }).create();
        showThemedDialog(dialog);
    }

    private GradientDrawable panelBackgroundDrawable(int fill, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(4));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    /** Applies the current palette to every standard dialog surface, title, and action button. */
    private void showThemedDialog(AlertDialog dialog) {
        DialogTheme.show(this, dialog);
    }

    private void installLauncherShortcutIfNeeded() {
        if (getSharedPreferences("app", MODE_PRIVATE).getBoolean("launcher_shortcut_sent", false)) return;
        try {
            Intent shortcut = new Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            shortcut.putExtra(Intent.EXTRA_SHORTCUT_NAME, "PlanetHour");
            shortcut.putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE,
                    Intent.ShortcutIconResource.fromContext(this, R.mipmap.ic_launcher));
            shortcut.putExtra(Intent.EXTRA_SHORTCUT_INTENT, new Intent(this, MainActivity.class));
            sendBroadcast(shortcut);
        } catch (RuntimeException ignored) {}
        getSharedPreferences("app", MODE_PRIVATE).edit().putBoolean("launcher_shortcut_sent", true).apply();
    }

    private void showThemeMenu() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(4), dp(12), dp(4));
        panel.setBackgroundColor(SURFACE);
        final int[] pendingTheme = {ThemeStore.selected(this)};
        final String[] pendingMode = {planetDisplayMode};
        TextView[] swatches = new TextView[ThemeStore.NAMES.length];
        for (int i = 0; i < ThemeStore.NAMES.length; i++) {
            final int theme = i;
            TextView swatch = text(ThemeStore.NAMES[i] + (pendingTheme[0] == i ? "  ✓" : ""), 15,
                    contrastColor(ThemeStore.backgroundFor(this, i)), true);
            swatch.setGravity(Gravity.CENTER_VERTICAL);
            swatch.setPadding(dp(14), 0, dp(14), 0);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(ThemeStore.backgroundFor(this, i));
            bg.setCornerRadius(dp(5));
            bg.setStroke(dp(1), ThemeStore.borderFor(this, i));
            swatch.setBackground(bg);
            panel.addView(swatch, params(-1, dp(44)));
            swatches[i] = swatch;
            swatch.setOnClickListener(v -> {
                pendingTheme[0] = theme;
                for (int j = 0; j < swatches.length; j++) swatches[j].setText(ThemeStore.NAMES[j] + (pendingTheme[0] == j ? "  ✓" : ""));
            });
        }
        TextView displayTitle = text("Planet display", 14, TEXT, true);
        displayTitle.setGravity(Gravity.CENTER_VERTICAL);
        panel.addView(displayTitle, params(-1, dp(36)));
        String[] modes = {"Planet icons", "Planet symbols", "None"};
        String[] values = {"icons", "symbols", "none"};
        TextView[] modeViews = new TextView[modes.length];
        for (int i = 0; i < modes.length; i++) {
            final String value = values[i];
            TextView mode = text(modes[i] + (value.equals(pendingMode[0]) ? "  ✓" : ""), 14,
                    contrastColor(SURFACE), false);
            mode.setGravity(Gravity.CENTER_VERTICAL);
            mode.setPadding(dp(14), 0, dp(14), 0);
            android.graphics.drawable.GradientDrawable modeBackground = new android.graphics.drawable.GradientDrawable();
            modeBackground.setColor(SURFACE);
            modeBackground.setCornerRadius(dp(4));
            modeBackground.setStroke(dp(1), BORDER);
            mode.setBackground(modeBackground);
            panel.addView(mode, params(-1, dp(40)));
            modeViews[i] = mode;
            mode.setOnClickListener(v -> {
                pendingMode[0] = value;
                for (int j = 0; j < modeViews.length; j++) modeViews[j].setText(modes[j] + (values[j].equals(pendingMode[0]) ? "  ✓" : ""));
            });
        }
        AlertDialog themeDialog = new AlertDialog.Builder(this).setTitle("Themes").setView(panel)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", (ignored, which) -> {
                    ThemeStore.select(this, pendingTheme[0]);
                    ThemeStore.setDisplayMode(this, pendingMode[0]);
                    recreate();
                }).create();
        showThemedDialog(themeDialog);
    }

    private int contrastColor(int color) {
        return (Color.red(color) * 299 + Color.green(color) * 587 + Color.blue(color) * 114) > 145000
                ? Color.BLACK : Color.WHITE;
    }

    private void renderHours() {
        if (content == null || location == null) return;
        final int renderVersion = ++scheduleRenderVersion;
        int priorScrollY = scrollContainer.getScrollY();
        content.removeAllViews();
        placeButton.setText(location.name);
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM yy", Locale.getDefault());
        dateFormat.setTimeZone(location.zone());
        dateButton.setText(dateFormat.format(selectedDay.getTime()));
        updateCounters();

        List<HourSegment> periods;
        try {
            periods = HoraEngine.forDate(location,
                    selectedDay.get(Calendar.YEAR), selectedDay.get(Calendar.MONTH), selectedDay.get(Calendar.DAY_OF_MONTH),
                    location.zone());
        } catch (RuntimeException error) {
            sunriseLabel.setText("Sunrise  —");
            sunsetLabel.setText("Sunset  —");
            dayPlanetLabel.setText("DAY PLANET - UNAVAILABLE");
            nextSunriseTimeLabel.setText("—");
            return;
        }

        HourSegment firstDay = null;
        HourSegment lastDay = null;
        long nextSunriseMillis = Long.MIN_VALUE;
        activeHoraRow = null;
        long now = System.currentTimeMillis();
        HourSegment current = null;
        Calendar currentPlanetaryDate = HoraEngine.planetaryDateAt(location, now, location.zone());
        boolean selectedToday = sameCalendarDate(selectedDay, currentPlanetaryDate);
        for (HourSegment period : periods) {
            if (!period.special && period.daytime) {
                if (firstDay == null) firstDay = period;
                lastDay = period;
            } else if (!period.special && !period.daytime) {
                nextSunriseMillis = Math.max(nextSunriseMillis, period.endMillis);
            }
        }
        if (selectedToday) current = HoraEngine.currentHora(location, now, location.zone());

        sunriseLabel.setText(firstDay == null ? "Sunrise  —" : "Sunrise  " + formatTime(firstDay.startMillis));
        sunsetLabel.setText(lastDay == null ? "Sunset  —" : "Sunset  " + formatTime(lastDay.endMillis));
        dayPlanetLabel.setText(firstDay == null ? "DAY PLANET - UNAVAILABLE"
                : "DAY PLANET - " + firstDay.name.toUpperCase(Locale.ROOT));
        nextSunriseTimeLabel.setText(nextSunriseMillis == Long.MIN_VALUE
                ? "—" : formatTime(nextSunriseMillis));
        boolean nightStartSpacerAdded = false;
        for (HourSegment period : periods) {
            if (!period.special && !period.daytime && !nightStartSpacerAdded) {
                View spacer = new View(this);
                content.addView(spacer, params(1, dp(12)));
                nightStartSpacerAdded = true;
            }
            boolean active = samePeriod(period, current)
                    || (selectedToday && period.special && now >= period.startMillis && now < period.endMillis);
            View row = hourRow(period, active);
            content.addView(row);
            if (active) activeHoraRow = row;
        }
        View rowToReveal = activeHoraRow;
        scrollContainer.post(() -> {
            if (renderVersion != scheduleRenderVersion) return;
            if (!initialSchedulePositioned && rowToReveal != null) {
                revealCurrentHora(rowToReveal, renderVersion, 0);
            } else {
                scrollContainer.scrollTo(0, priorScrollY);
            }
        });
    }

    private void revealCurrentHora(View row, int renderVersion, int attempt) {
        if (renderVersion != scheduleRenderVersion || initialSchedulePositioned || row.getParent() != content) return;
        if (scrollContainer.getHeight() == 0 || row.getHeight() == 0) {
            if (attempt < 12) scrollContainer.postDelayed(() -> revealCurrentHora(row, renderVersion, attempt + 1), 32L);
            return;
        }
        scrollContainer.scrollTo(0, Math.max(0, row.getTop() - dp(80)));
        initialSchedulePositioned = true;
    }

    private View hourRow(HourSegment segment, boolean current) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(11), dp(14), dp(11));
        GradientDrawable rowBackground = new GradientDrawable();
        rowBackground.setColor(current ? SELECTED_ROW : (segment.daytime ? dayRowSurface() : nightRowSurface()));
        rowBackground.setCornerRadius(dp(4));
        rowBackground.setStroke(dp(1), current ? BORDER : BORDER);
        row.setBackground(rowBackground);
        row.setClickable(true);
        row.setOnClickListener(view -> showSchedulePeriod(segment));
        LinearLayout.LayoutParams rowParams = params(-1, -2);
        rowParams.bottomMargin = dp(3);
        row.setLayoutParams(rowParams);

        if ("icons".equals(planetDisplayMode)) {
            Bitmap icon = planetIcon(segment.name);
            if (icon != null) {
                ImageView image = new ImageView(this);
                image.setImageBitmap(icon);
                image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                LinearLayout.LayoutParams iconParams = params(dp(34), dp(34));
                iconParams.rightMargin = dp(8);
                row.addView(image, iconParams);
            }
        } else if ("symbols".equals(planetDisplayMode)) {
            TextView symbol = text(PlanetSymbols.symbol(segment.name), 23, current ? contrastColor(SELECTED_ROW) : TEXT, true);
            symbol.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams symbolParams = params(dp(34), dp(34));
            symbolParams.rightMargin = dp(8);
            row.addView(symbol, symbolParams);
        }

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(segment.name, 15,
                current ? contrastColor(SELECTED_ROW) : (segment.special ? ACCENT : TEXT), current || segment.special);
        name.setTypeface(Typeface.create(Typeface.MONOSPACE, current || segment.special ? Typeface.BOLD : Typeface.NORMAL));
        String spanText = segment.daytime ? "Day span" : "Night span";
        if (ZodiacSettings.enabled(this)) {
            String zodiac = ZodiacEngine.label(this, segment.name, segment.startMillis);
            if (zodiac != null) spanText = zodiac;
        }
        TextView span = text(spanText, 12,
                current ? contrastColor(SELECTED_ROW) : MUTED, current);
        span.setTypeface(Typeface.create(Typeface.MONOSPACE, current ? Typeface.BOLD : Typeface.NORMAL));
        labels.addView(name);
        labels.addView(span);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));

        TextView times = text(formatTime(segment.startMillis) + " – " + formatTime(segment.endMillis), 14,
                current ? contrastColor(SELECTED_ROW) : TEXT, current);
        times.setTypeface(Typeface.create(Typeface.MONOSPACE, current ? Typeface.BOLD : Typeface.NORMAL));
        times.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(times);
        return row;
    }

    private Bitmap planetIcon(String name) {
        String key;
        if (name.startsWith("Rahu")) key = "rahu";
        else if (name.startsWith("Gulika")) key = "gulika";
        else if (name.startsWith("Yamaganda")) key = "yamag";
        else if (name.startsWith("Ketu")) key = "ketu";
        else key = name.toLowerCase(Locale.ROOT);
        if (planetIcons.containsKey(key)) return planetIcons.get(key);
        try (java.io.InputStream input = getAssets().open("planets/" + key + ".png")) {
            Bitmap icon = BitmapFactory.decodeStream(input);
            planetIcons.put(key, icon);
            return icon;
        } catch (IOException ignored) {
            planetIcons.put(key, null);
            return null;
        }
    }

    /** Day rows are 25% lighter than the theme surface. */
    private int dayRowSurface() {
        return Color.rgb(
                Math.round(Color.red(SURFACE) * .75f + 255 * .25f),
                Math.round(Color.green(SURFACE) * .75f + 255 * .25f),
                Math.round(Color.blue(SURFACE) * .75f + 255 * .25f));
    }

    /** Night rows are 25% darker than the theme surface. */
    private int nightRowSurface() {
        return Color.rgb(
                Math.round(Color.red(SURFACE) * .75f),
                Math.round(Color.green(SURFACE) * .75f),
                Math.round(Color.blue(SURFACE) * .75f));
    }

    private void showSchedulePeriod(HourSegment segment) {
        long now = System.currentTimeMillis();
        if (segment.special || segment.startMillis > now) {
            PlanetInfoDialog.show(this, "About " + segment.name, segment.name);
            return;
        }
        HourSegment current = HoraEngine.currentHora(location, now, location.zone());
        String title = current != null && samePeriod(current, segment)
                ? "How's the current hour going?"
                : "How was the time from " + formatTime(segment.startMillis) + " to "
                        + formatTime(segment.endMillis) + "?";
        showHoraPrompt(segment, title, false,
                PlanetInfoDialog.description(segment.name));
    }

    private void showLocationOptions() {
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Location")
                .setItems(new String[]{"Search by place name", "Enter coordinates"}, (ignored, which) -> {
                    if (which == 0) showPlacePicker();
                    else showCoordinateEntry();
                }).setNegativeButton("Cancel", null).create();
        showThemedDialog(dialog);
    }

    private void showPlacePicker() {
        EditText search = editText("Search city or place name", InputType.TYPE_CLASS_TEXT);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        List<PlaceSearchResult> results = new ArrayList<>();
        List<PlaceSearchResult> onlineResults = new ArrayList<>();
        String[] onlineQuery = {""};
        ArrayAdapter<PlaceSearchResult> adapter = new ArrayAdapter<PlaceSearchResult>(this,
                android.R.layout.simple_list_item_1, results) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(TEXT);
                view.setBackgroundColor(SURFACE);
                view.setPadding(dp(16), dp(10), dp(16), dp(10));
                return view;
            }
        };
        ListView list = new ListView(this);
        list.setAdapter(adapter);
        TextView status = text("Type a name to search saved offline cities, or search online for more places.",
                13, MUTED, false);
        status.setPadding(dp(16), dp(8), dp(16), dp(8));
        Button onlineSearch = button("Search online");
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(search);
        box.addView(onlineSearch, params(-1, dp(44)));
        box.addView(status);
        box.addView(list, new LinearLayout.LayoutParams(-1, dp(360)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Search places")
                .setView(box).setNegativeButton("Cancel", null).create();
        Runnable refreshResults = () -> {
            String query = search.getText().toString().trim();
            results.clear();
            if (query.isEmpty()) {
                status.setText("Type a name to search saved offline cities, or search online for more places.");
            } else {
                if (query.equalsIgnoreCase(onlineQuery[0])) results.addAll(onlineResults);
                int matches = 0;
                for (PlaceChoice place : places) {
                    if (!place.label.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))) continue;
                    TrackerLocation offlineLocation = place.toLocation();
                    if (isDuplicateOfOnline(offlineLocation, results)) continue;
                    results.add(new PlaceSearchResult(place.label, offlineLocation, false));
                    if (++matches >= 100) break;
                }
                status.setText(results.isEmpty() ? "No matches yet. Try an online search." :
                        "Online results appear first; saved offline cities remain available below.");
            }
            adapter.notifyDataSetChanged();
        };
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                refreshResults.run();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        Runnable runOnlineSearch = () -> searchPlacesOnline(search.getText().toString(), dialog,
                status, results, onlineResults, onlineQuery, refreshResults);
        onlineSearch.setOnClickListener(view -> runOnlineSearch.run());
        search.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                runOnlineSearch.run();
                return true;
            }
            return false;
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            saveLocation(adapter.getItem(position).location);
            dialog.dismiss();
        });
        showThemedDialog(dialog);
        refreshResults.run();
    }

    private void searchPlacesOnline(String query, AlertDialog dialog, TextView status,
                                    List<PlaceSearchResult> results, List<PlaceSearchResult> onlineResults,
                                    String[] onlineQuery, Runnable refreshResults) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            status.setText("Enter a place name to search online.");
            return;
        }
        if (!Geocoder.isPresent()) {
            status.setText("Online place search is unavailable on this device. Offline city search still works.");
            return;
        }
        status.setText("Searching online…");
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                geocoder.getFromLocationName(trimmed, 8, new Geocoder.GeocodeListener() {
                    @Override public void onGeocode(List<Address> addresses) {
                        runOnUiThread(() -> applyOnlineResults(trimmed, addresses, dialog, status,
                                results, onlineResults, onlineQuery, refreshResults));
                    }

                    @Override public void onError(String errorMessage) {
                        runOnUiThread(() -> {
                            if (dialog.isShowing()) status.setText(
                                    "Online search failed. Saved offline city matches are still available.");
                        });
                    }
                });
            } catch (RuntimeException error) {
                status.setText("Online search failed. Saved offline city matches are still available.");
            }
        } else {
            GEOCODER_EXECUTOR.execute(() -> {
                try {
                    List<Address> addresses = geocoder.getFromLocationName(trimmed, 8);
                    runOnUiThread(() -> applyOnlineResults(trimmed, addresses, dialog, status,
                            results, onlineResults, onlineQuery, refreshResults));
                } catch (IOException | RuntimeException error) {
                    runOnUiThread(() -> {
                        if (dialog.isShowing()) status.setText(
                                "Online search failed. Saved offline city matches are still available.");
                    });
                }
            });
        }
    }

    private void applyOnlineResults(String query, List<Address> addresses, AlertDialog dialog, TextView status,
                                    List<PlaceSearchResult> results, List<PlaceSearchResult> onlineResults,
                                    String[] onlineQuery, Runnable refreshResults) {
        if (!dialog.isShowing()) return;
        onlineResults.clear();
        if (addresses != null) {
            for (Address address : addresses) {
                if (!address.hasLatitude() || !address.hasLongitude()) continue;
                String label = address.getAddressLine(0);
                if (label == null || label.trim().isEmpty()) label = address.getFeatureName();
                if (label == null || label.trim().isEmpty()) label = query;
                onlineResults.add(new PlaceSearchResult(label,
                        new TrackerLocation(label, address.getLatitude(), address.getLongitude()), true));
            }
        }
        onlineQuery[0] = query;
        refreshResults.run();
        if (onlineResults.isEmpty()) status.setText(
                "No online matches. Saved offline city matches are still available.");
    }

    private boolean isDuplicateOfOnline(TrackerLocation offline, List<PlaceSearchResult> visibleResults) {
        for (PlaceSearchResult visible : visibleResults) {
            if (!visible.online) continue;
            if (visible.location.name.equalsIgnoreCase(offline.name)) return true;
            double latDifference = Math.abs(visible.location.latitude - offline.latitude);
            double lonDifference = Math.abs(visible.location.longitude - offline.longitude);
            if (latDifference < .04 && lonDifference < .04) return true;
        }
        return false;
    }

    private void saveLocation(TrackerLocation saved) {
        if (!saved.timeZoneExplicit) {
            showTimezoneChooser(saved);
            return;
        }
        location = saved;
        LocationStore.save(this, location);
        if (showingCurrentPlanetaryDay) {
            selectedDay = HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), location.zone());
        }
        observedHora = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        HoraAlarmScheduler.scheduleNext(this);
        renderHours();
    }

    private void showTimezoneChooser(TrackerLocation pending) {
        String[] zones = java.util.TimeZone.getAvailableIDs();
        java.util.Arrays.sort(zones);
        android.widget.Spinner spinner = new android.widget.Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_dropdown_item, zones) {
            @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(TEXT);
                view.setBackgroundColor(SURFACE);
                view.setPadding(dp(10), dp(6), dp(10), dp(6));
                return view;
            }
            @Override public View getDropDownView(int position, View convertView, android.view.ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(TEXT);
                view.setBackgroundColor(SURFACE);
                view.setPadding(dp(10), dp(10), dp(10), dp(10));
                return view;
            }
        };
        spinner.setAdapter(adapter);
        spinner.setBackground(panelBackgroundDrawable(SURFACE, BORDER));
        String currentId = pending.timeZoneId;
        int selected = java.util.Arrays.binarySearch(zones, currentId);
        spinner.setSelection(selected >= 0 ? selected : Math.max(0, java.util.Arrays.binarySearch(zones,
                java.util.TimeZone.getDefault().getID())));
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(4), dp(16), dp(4));
        TextView hint = text("Choose the timezone for " + pending.name
                + ". The phone timezone is selected until you confirm one.", 13, TEXT, false);
        hint.setPadding(0, 0, 0, dp(8));
        panel.addView(hint, params(-1, -2));
        panel.addView(spinner, params(-1, dp(52)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Location timezone")
                .setView(panel).setNegativeButton("Cancel", null)
                .setPositiveButton("Use timezone", (ignored, which) -> {
                    String zoneId = (String) spinner.getSelectedItem();
                    saveLocation(new TrackerLocation(pending.name, pending.latitude, pending.longitude, zoneId));
                }).create();
        showThemedDialog(dialog);
    }

    private void showCoordinateEntry() {
        LinearLayout fields = new LinearLayout(this);
        fields.setOrientation(LinearLayout.VERTICAL);
        fields.setPadding(dp(20), dp(4), dp(20), 0);
        EditText name = editText("Location name", InputType.TYPE_CLASS_TEXT);
        EditText latitude = editText("Latitude (−90 to 90)", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        EditText longitude = editText("Longitude (−180 to 180)", InputType.TYPE_CLASS_NUMBER
                | InputType.TYPE_NUMBER_FLAG_DECIMAL | InputType.TYPE_NUMBER_FLAG_SIGNED);
        fields.addView(name);
        fields.addView(latitude);
        fields.addView(longitude);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Enter coordinates")
                .setView(fields).setNegativeButton("Cancel", null)
                .setPositiveButton("Save location", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            try {
                TrackerLocation saved = new TrackerLocation(name.getText().toString(),
                        Double.parseDouble(latitude.getText().toString().trim()),
                        Double.parseDouble(longitude.getText().toString().trim()));
                dialog.dismiss();
                saveLocation(saved);
            } catch (RuntimeException error) {
                Toast.makeText(this, error.getMessage() == null ? "Check the location values" : error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }));
        showThemedDialog(dialog);
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedDay.set(year, month, dayOfMonth, 12, 0, 0);
            selectedDay.set(Calendar.MILLISECOND, 0);
            showingCurrentPlanetaryDay = sameCalendarDate(selectedDay,
                    HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), location.zone()));
            renderHours();
        }, selectedDay.get(Calendar.YEAR), selectedDay.get(Calendar.MONTH), selectedDay.get(Calendar.DAY_OF_MONTH));
        showThemedDialog(dialog);
        DialogTheme.highlightDateNumber(dialog, this, selectedDay.get(Calendar.DAY_OF_MONTH));
    }

    private void rollDate(int amount) {
        selectedDay.add(Calendar.DATE, amount);
        Calendar currentPlanetaryDate = HoraEngine.planetaryDateAt(
                location, System.currentTimeMillis(), location.zone());
        showingCurrentPlanetaryDay = sameCalendarDate(selectedDay, currentPlanetaryDate);
        renderHours();
    }

    private Button dateArrow(String glyph) {
        Button arrow = button(glyph);
        arrow.setTextSize(25);
        arrow.setMinWidth(0);
        arrow.setContentDescription(glyph.equals("‹") ? "Previous date" : "Next date");
        return arrow;
    }

    private void updateAutomaticPlanetaryDate() {
        if (!showingCurrentPlanetaryDay) return;
        Calendar nowPlanetaryDate = HoraEngine.planetaryDateAt(
                location, System.currentTimeMillis(), location.zone());
        if (!sameCalendarDate(selectedDay, nowPlanetaryDate)) {
            selectedDay = nowPlanetaryDate;
            initialSchedulePositioned = false;
        }
    }

    private void loadPlaces() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getAssets().open("data/cities.csv"), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] fields = line.split(";", -1);
                if (fields.length != 7) continue;
                places.add(new PlaceChoice(fields[1] + ", " + fields[0], fields[2],
                        fields[4].equalsIgnoreCase("N"), fields[3], fields[5].equalsIgnoreCase("E"), fields[6]));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Unable to load the offline city list", e);
        }
    }

    private void updateCounters() {
        if (counterRow == null) return;
        counterRow.removeAllViews();
        TrackerDatabase db = new TrackerDatabase(this);
        int[] totals;
        HourSegment currentHora = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        if (countersTitle != null) {
            countersTitle.setText(currentHora == null ? "YOUR PLANET HOUR SCORE FOR TODAY"
                    : "YOUR " + currentHora.name.toUpperCase(Locale.ROOT) + " HOUR SCORE FOR TODAY");
        }
        try {
            totals = db.totalsForPlanetDay(currentHora == null ? null : currentHora.name,
                    location, System.currentTimeMillis(), location.zone());
        } finally {
            db.close();
        }
        int[] colors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169),
                Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        int[] textColors = {Color.WHITE, Color.WHITE, Color.WHITE, Color.rgb(33, 27, 22)};
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            TextView value = text(TrackerDatabase.LABELS[i] + "\n" + totals[i], 12, textColors[i], true);
            value.setGravity(Gravity.CENTER);
            value.setPadding(dp(3), dp(3), dp(3), dp(3));
            value.setBackgroundColor(colors[i]);
            value.setClickable(true);
            value.setOnClickListener(view -> startActivity(new Intent(this, PlanetScoresActivity.class)));
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) cell.leftMargin = dp(4);
            counterRow.addView(value, cell);
        }
    }

    private void showAllPlanetScores() {
        TrackerDatabase db = new TrackerDatabase(this);
        int[][] totals;
        try { totals = db.totalsByPlanet(PLANETS); } finally { db.close(); }
        LinearLayout table = new LinearLayout(this);
        table.setOrientation(LinearLayout.VERTICAL);
        table.setPadding(dp(12), dp(4), dp(12), dp(4));
        int[] scoreColors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169),
                Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        LinearLayout header = new LinearLayout(this);
        header.addView(text("Planet", 12, MUTED, true), new LinearLayout.LayoutParams(0, -2, 1.2f));
        for (int c = 0; c < TrackerDatabase.LABELS.length; c++) {
            header.addView(text(TrackerDatabase.LABELS[c], 11, scoreColors[c], true),
                    new LinearLayout.LayoutParams(0, -2, 1));
        }
        table.addView(header);
        for (int p = 0; p < PLANETS.length; p++) {
            final int row = p;
            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(0, dp(7), 0, dp(7));
            line.setClickable(true);
            line.setOnClickListener(v -> showPlanetScorePrompt(PLANETS[row]));
            line.addView(text(PLANETS[p], 13, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1.2f));
            for (int c = 0; c < TrackerDatabase.CATEGORIES.length; c++) {
                line.addView(text(Integer.toString(totals[p][c]), 13, scoreColors[c], true), new LinearLayout.LayoutParams(0, -2, 1));
            }
            table.addView(line);
        }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("All planet scores")
                .setView(table).setNegativeButton("Clear all", (d, w) -> {
                    TrackerDatabase clearDb = new TrackerDatabase(this);
                    try { clearDb.clearAll(); } finally { clearDb.close(); }
                    updateCounters();
                    TrackerWidgetProvider.updateAll(this);
                }).setPositiveButton("Ok", null).create();
        showThemedDialog(dialog);
    }

    private void showPlanetScorePrompt(String planet) {
        long now = System.currentTimeMillis();
        HourSegment current = HoraEngine.currentHora(location, now, location.zone());
        HourSegment period = current != null && planet.equalsIgnoreCase(current.name)
                ? current : new HourSegment(planet, now, now + 1, true, false);
        showHoraPrompt(period, "modify " + planet + " score", false);
    }

    private void enableAlerts() {
        HoraNotification.createChannel(this);
        showAlertAccessRationale(false);
    }

    private void showAlertAccessRationale(boolean firstRun) {
        String message = "PlanetHour uses notifications to keep a two-line current-hora status visible and to alert when a hora changes. "
                + "Alarms & reminders allow alerts to line up with hora boundaries. Allowing background battery use helps Android keep this monitor running.\n\n"
                + "Internet access enables searching place names online; Android grants this access at install, so it has no permission popup. "
                + "A place name you search is sent to the device's geocoding provider. Saved coordinates and tracker history stay on this device; PlanetHour has no app server.";
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(firstRun ? "Set up PlanetHour access" : "PlanetHour alerts and access")
                .setMessage(message)
                .setPositiveButton("Continue", (ignored, which) -> {
                    getSharedPreferences("permissions", MODE_PRIVATE).edit()
                            .putBoolean("first_run_rationale_seen", true).apply();
                    requestNotificationAccess();
                })
                .setNegativeButton(firstRun ? "Not now" : "Cancel", (ignored, which) -> {
                    if (firstRun) {
                        getSharedPreferences("permissions", MODE_PRIVATE).edit()
                                .putBoolean("first_run_rationale_seen", true).apply();
                        launchDeferredScreensaver();
                    }
                })
                .setCancelable(false)
                .create();
        showThemedDialog(dialog);
    }

    private void requestNotificationAccess() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }
        requestExactAlarmAccess();
    }

    private void requestExactAlarmAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager manager = (AlarmManager) getSystemService(ALARM_SERVICE);
            if (manager != null && !manager.canScheduleExactAlarms()) {
                Intent settings = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:" + getPackageName()));
                try {
                    startActivityForResult(settings, REQUEST_EXACT_ALARM);
                    return;
                } catch (RuntimeException ignored) {}
            }
        }
        HoraAlarmScheduler.scheduleNext(this);
        requestBatteryOptimizationAccess();
    }

    private void requestBatteryOptimizationAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.os.PowerManager power = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            if (power != null && !power.isIgnoringBatteryOptimizations(getPackageName())) {
                Intent settings = new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS);
                try {
                    startActivity(settings);
                } catch (RuntimeException ignored) {}
            }
        }
        finishAlertAccessSetup();
    }

    private void finishAlertAccessSetup() {
        getSharedPreferences("permissions", MODE_PRIVATE).edit()
                .putBoolean("monitoring_enabled", true).apply();
        HoraAlarmScheduler.scheduleNext(this);
        PlanetHourMonitorService.start(this);
        Toast.makeText(this, "PlanetHour hora monitoring is on", Toast.LENGTH_SHORT).show();
        launchDeferredScreensaver();
    }

    private void launchDeferredScreensaver() {
        if (!launchScreensaverAfterAccessSetup) return;
        launchScreensaverAfterAccessSetup = false;
        startActivity(new Intent(this, ScreensaverActivity.class));
    }

    private void handleForegroundHoraChange() {
        HourSegment current = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        if (PlanetHourMonitorService.isEnabled(this)
                && current != null && observedHora != null && current.startMillis != observedHora.startMillis) {
            showHoraPrompt(observedHora);
        }
        observedHora = current;
    }

    private void openPromptFromIntent(Intent intent) {
        if (intent != null && HoraAlertReceiver.ACTION_OPEN_PROMPT.equals(intent.getAction())) {
            HourSegment ended = HoraAlertReceiver.fromIntent(intent);
            showHoraPrompt(ended, "How did the last hour go?", true, null, false);
        }
    }

    private void showCurrentHourPrompt() {
        HourSegment current = HoraEngine.currentHora(location, System.currentTimeMillis(), location.zone());
        if (current != null) showHoraPrompt(current, "How's the current hour going?", false, null);
    }

    private void showHoraPrompt(HourSegment ended) {
        showHoraPrompt(ended, "How did the last hour go?", true, null);
    }

    private void showHoraPrompt(HourSegment ended, String title, boolean deduplicate) {
        showHoraPrompt(ended, title, deduplicate, null);
    }

    private void showHoraPrompt(HourSegment ended, String title, boolean deduplicate, String aboutMessage) {
        showHoraPrompt(ended, title, deduplicate, aboutMessage, true);
    }

    private void showHoraPrompt(HourSegment ended, String title, boolean deduplicate,
                                String aboutMessage, boolean playFeedback) {
        if (deduplicate) {
            if (ended.endMillis == lastPromptedEndMillis) return;
            lastPromptedEndMillis = ended.endMillis;
        }
        if (horaDialog != null && horaDialog.isShowing()) return;
        if (!resumed && playFeedback) playReminder();
        stagedEvents.clear();
        stagedTotals.clear();
        promptBaseTotals.clear();
        TrackerDatabase promptDb = new TrackerDatabase(this);
        boolean scoresEntered;
        try {
            long reference = ended == null ? System.currentTimeMillis() : ended.startMillis;
            int[] existing = promptDb.totalsForPlanetDay(ended == null ? null : ended.name,
                    location, reference, location.zone());
            for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
                promptBaseTotals.put(TrackerDatabase.CATEGORIES[i], existing[i]);
            }
            scoresEntered = promptDb.hasScoresForPeriod(ended);
        } finally {
            promptDb.close();
        }
        pendingPopupTaps.clear();
        stagedButtons.clear();

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(4), dp(18), dp(2));
        if (aboutMessage != null) {
            TextView about = text(aboutMessage, 14, Color.rgb(55, 45, 37), false);
            about.setPadding(0, dp(4), 0, dp(10));
            panel.addView(about);
        }
        panel.addView(text("" + ended.name + " hora · " + formatTime(ended.startMillis)
                + "–" + formatTime(ended.endMillis), 14, MUTED, false));
        int[] colors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169),
                Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        int[] textColors = {Color.WHITE, Color.WHITE, Color.WHITE, Color.rgb(33, 27, 22)};
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            final String category = TrackerDatabase.CATEGORIES[i];
            LinearLayout actionRow = new LinearLayout(this);
            actionRow.setGravity(Gravity.CENTER_VERTICAL);
            Button minus = new Button(this);
            minus.setText("−");
            minus.setTextSize(20);
            minus.setTextColor(textColors[i]);
            minus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[i]));
            actionRow.addView(minus, params(dp(52), dp(50)));
            Button action = new Button(this);
            action.setAllCaps(false);
            action.setTextColor(textColors[i]);
            action.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[i]));
            LinearLayout.LayoutParams actionParams = params(0, dp(50));
            actionParams.weight = 1;
            actionRow.addView(action, actionParams);
            Button plus = new Button(this);
            plus.setText("+");
            plus.setTextSize(20);
            plus.setTextColor(textColors[i]);
            plus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[i]));
            actionRow.addView(plus, params(dp(52), dp(50)));
            panel.addView(actionRow);
            stagedButtons.put(category, action);
            long eventSeconds = popupEventSeconds(ended.endMillis);
            if (!scoresEntered && (stagedEvents.isEmpty() || !stagedTotals.containsKey(category))) {
                stage(category, ScoreSettings.defaultDelta(this), eventSeconds);
            }
            minus.setOnClickListener(view -> { systemButtonFeedback(view); stage(category, -1, eventSeconds); });
            plus.setOnClickListener(view -> { systemButtonFeedback(view); stage(category, 1, eventSeconds); });
            updateStagedButton(category);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(panel)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("OK", null)
                .create();
        horaDialog = dialog;
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            flushPendingPopupTaps();
            savePopupEvents(ended);
            dialog.dismiss();
        }));
        dialog.setOnDismissListener(ignored -> {
            for (PendingPopupTap tap : pendingPopupTaps.values()) tapHandler.removeCallbacks(tap.commit);
            pendingPopupTaps.clear();
            stagedEvents.clear();
            stagedTotals.clear();
            promptBaseTotals.clear();
            stagedButtons.clear();
            horaDialog = null;
        });
        showThemedDialog(dialog);
    }

    private void handlePopupTap(String category, long horaEndMillis) {
        long now = System.currentTimeMillis();
        long eventSeconds = popupEventSeconds(horaEndMillis);
        PendingPopupTap previous = pendingPopupTaps.get(category);
        if (previous != null && now - previous.tappedAtMillis <= DOUBLE_TAP_MS) {
            tapHandler.removeCallbacks(previous.commit);
            pendingPopupTaps.remove(category);
            stage(category, -1, eventSeconds);
            return;
        }
        PendingPopupTap current = new PendingPopupTap(now, () -> {
            if (pendingPopupTaps.get(category) == null
                    || pendingPopupTaps.get(category).tappedAtMillis != now) return;
            pendingPopupTaps.remove(category);
            stage(category, 1, eventSeconds);
        });
        current.horaEndMillis = horaEndMillis;
        pendingPopupTaps.put(category, current);
        tapHandler.postDelayed(current.commit, DOUBLE_TAP_MS);
    }

    private long popupEventSeconds(long horaEndMillis) {
        long now = System.currentTimeMillis();
        return horaEndMillis <= now ? Math.max(0L, horaEndMillis / 1000L - 60L) : now / 1000L;
    }

    private void flushPendingPopupTaps() {
        for (Map.Entry<String, PendingPopupTap> entry : new ArrayList<>(pendingPopupTaps.entrySet())) {
            PendingPopupTap tap = entry.getValue();
            tapHandler.removeCallbacks(tap.commit);
            stage(entry.getKey(), 1, tap.tappedAtMillis / 1000L);
        }
        pendingPopupTaps.clear();
    }

    private void stage(String category, int delta, long eventSeconds) {
        Integer existing = stagedTotals.get(category);
        int current = existing == null ? 0 : existing;
        int next = current + delta;
        if (ScoreSettings.disallowZero(this) && next == 0) next = delta > 0 ? 1 : -1;
        int max = ScoreSettings.maxChange(this);
        next = Math.max(-max, Math.min(max, next));
        if (ScoreSettings.disallowZero(this) && next == 0) return;
        int applied = next - current;
        int unit = applied < 0 ? -1 : 1;
        for (int i = 0; i < Math.abs(applied); i++) {
            stagedEvents.add(new StagedEvent(category, unit, eventSeconds));
        }
        stagedTotals.put(category, next);
        updateStagedButton(category);
    }

    private void updateStagedButton(String category) {
        Button button = stagedButtons.get(category);
        if (button == null) return;
        int index = -1;
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            if (TrackerDatabase.CATEGORIES[i].equals(category)) index = i;
        }
        Integer staged = stagedTotals.get(category);
        int value = staged == null ? 0 : staged;
        Integer base = promptBaseTotals.get(category);
        int existing = base == null ? 0 : base;
        String suffix = value == 0 ? "" : String.format(Locale.ROOT, "  (%+d staged)", value);
        button.setText(TrackerDatabase.LABELS[index] + ": " + existing + suffix);
    }

    private void savePopupEvents(HourSegment ended) {
        if (stagedEvents.isEmpty()) return;
        TrackerDatabase db = new TrackerDatabase(this);
        try {
            for (StagedEvent event : stagedEvents) {
                db.append(event.category, event.delta, TrackerDatabase.SOURCE_POPUP, ended, event.eventSeconds, true);
                for (HourSegment overlapping : overlappingHinduPeriods(ended)) {
                    db.append(event.category, event.delta, TrackerDatabase.SOURCE_POPUP,
                            overlapping, event.eventSeconds, true);
                }
            }
        } finally {
            db.close();
        }
        TrackerWidgetProvider.updateAll(this);
        renderHours();
    }

    private List<HourSegment> overlappingHinduPeriods(HourSegment regular) {
        List<HourSegment> result = new ArrayList<>();
        if (regular == null || regular.special || location == null) return result;
        try {
            for (HourSegment period : HoraEngine.aroundNow(location, regular.startMillis, location.zone())) {
                if (!period.special || !(period.name.startsWith("Rahu") || period.name.startsWith("Ketu"))) continue;
                if (period.startMillis < regular.endMillis && period.endMillis > regular.startMillis) result.add(period);
            }
        } catch (RuntimeException ignored) {}
        return result;
    }

    private void playReminder() {
        try {
            Uri sound = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION);
            android.media.Ringtone ringtone = android.media.RingtoneManager.getRingtone(this, sound);
            if (ringtone != null) ringtone.play();
        } catch (RuntimeException ignored) {}
        try {
            Vibrator vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = {0, 180, 100, 180};
                if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1));
                else vibrator.vibrate(pattern, -1);
            }
        } catch (RuntimeException ignored) {}
    }

    private String formatTime(long time) {
        return TimeDisplaySettings.format(this, time);
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(TEXT);
        button.setBackgroundTintList(null);
        button.setAllCaps(false);
        button.setPadding(dp(8), dp(4), dp(8), dp(4));
        GradientDrawable background = new GradientDrawable();
        background.setColor(SURFACE);
        background.setCornerRadius(dp(4));
        background.setStroke(dp(1), BORDER);
        button.setBackground(background);
        return button;
    }

    private void systemButtonFeedback(View view) {
        view.setSoundEffectsEnabled(true);
        view.playSoundEffect(android.view.SoundEffectConstants.CLICK);
        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private EditText editText(String hint, int inputType) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setHint(hint);
        edit.setInputType(inputType);
        return edit;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }

    private static boolean samePeriod(HourSegment left, HourSegment right) {
        return left != null && right != null && left.startMillis == right.startMillis;
    }

    private static boolean sameCalendarDate(Calendar left, Calendar right) {
        return left.get(Calendar.ERA) == right.get(Calendar.ERA)
                && left.get(Calendar.YEAR) == right.get(Calendar.YEAR)
                && left.get(Calendar.DAY_OF_YEAR) == right.get(Calendar.DAY_OF_YEAR);
    }

    private static final class PlaceChoice {
        final String label;
        final String latitude;
        final boolean northSouth;
        final String longitude;
        final boolean eastWest;
        final String timeZoneOffset;

        PlaceChoice(String label, String latitude, boolean northSouth, String longitude, boolean eastWest,
                    String timeZoneOffset) {
            this.label = label;
            this.latitude = latitude;
            this.northSouth = northSouth;
            this.longitude = longitude;
            this.eastWest = eastWest;
            this.timeZoneOffset = timeZoneOffset;
        }

        TrackerLocation toLocation() {
            return new TrackerLocation(label,
                    TrackerLocation.fromDdm(latitude, northSouth),
                    TrackerLocation.fromDdm(longitude, eastWest),
                    "GMT" + (timeZoneOffset.startsWith("+") || timeZoneOffset.startsWith("-")
                            ? timeZoneOffset : "+" + timeZoneOffset));
        }

        @Override public String toString() { return label; }
    }

    private static final class PlaceSearchResult {
        final String label;
        final TrackerLocation location;
        final boolean online;

        PlaceSearchResult(String label, TrackerLocation location, boolean online) {
            this.label = label;
            this.location = location;
            this.online = online;
        }

        @Override public String toString() { return label; }
    }

    private static final class PendingPopupTap {
        final long tappedAtMillis;
        final Runnable commit;
        long horaEndMillis;
        PendingPopupTap(long tappedAtMillis, Runnable commit) {
            this.tappedAtMillis = tappedAtMillis;
            this.commit = commit;
        }
    }

    private static final class StagedEvent {
        final String category;
        final int delta;
        final long eventSeconds;
        StagedEvent(String category, int delta, long eventSeconds) {
            this.category = category;
            this.delta = delta;
            this.eventSeconds = eventSeconds;
        }
    }
}
