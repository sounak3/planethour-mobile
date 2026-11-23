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
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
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

/** Today view, location entry, hora prompt, and local counter history. */
public final class MainActivity extends Activity {
    private static final int BACKGROUND = Color.rgb(28, 24, 21);
    private static final int SURFACE = Color.rgb(42, 36, 31);
    private static final int TEXT = Color.rgb(245, 238, 226);
    private static final int MUTED = Color.rgb(184, 170, 152);
    private static final int ACCENT = Color.rgb(218, 166, 103);
    private static final int STATIC_CHILD_COUNT = 5;
    private static final int REQUEST_NOTIFICATIONS = 912;
    private static final int REQUEST_EXACT_ALARM = 913;
    private static final long DOUBLE_TAP_MS = 350L;
    private static volatile boolean resumed;

    private final List<PlaceChoice> places = new ArrayList<>();
    private final Handler clockHandler = new Handler(Looper.getMainLooper());
    private final Handler tapHandler = new Handler(Looper.getMainLooper());
    private final Map<String, Integer> stagedTotals = new HashMap<>();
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
    private Button placeButton;
    private Button dateButton;
    private Button alertsButton;
    private Button menuButton;
    private AlertDialog horaDialog;
    private View activeHoraRow;
    private boolean initialSchedulePositioned;
    private boolean foregroundReceiverRegistered;
    private boolean showingCurrentPlanetaryDay = true;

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
        getWindow().setStatusBarColor(BACKGROUND);
        getWindow().setNavigationBarColor(BACKGROUND);
        location = LocationStore.load(this);
        selectedDay = HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), TimeZone.getDefault());
        loadPlaces();
        buildScreen();
        observedHora = HoraEngine.currentHora(location, System.currentTimeMillis(), TimeZone.getDefault());
        renderHours();
        HoraNotification.createChannel(this);
        handleActivityIntent(getIntent());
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
    protected void onResume() {
        super.onResume();
        resumed = true;
        IntentFilter filter = new IntentFilter(HoraAlertReceiver.ACTION_FOREGROUND_PROMPT);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(foregroundPromptReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(foregroundPromptReceiver, filter);
        }
        foregroundReceiverRegistered = true;
        HoraAlarmScheduler.scheduleNext(this);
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
            updateAlertsButton();
            HoraAlarmScheduler.scheduleNext(this);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_NOTIFICATIONS) requestExactAlarmAccess();
    }

    private void buildScreen() {
        scrollContainer = new ScrollView(this);
        scrollContainer.setFillViewport(true);
        scrollContainer.setBackgroundColor(BACKGROUND);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(20), dp(20), dp(28));
        scrollContainer.addView(content);
        setContentView(scrollContainer);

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
        LinearLayout.LayoutParams headerParams = params(-1, -2);
        headerParams.bottomMargin = dp(14);
        content.addView(header, headerParams);
        menuButton.setOnClickListener(this::showMainMenu);

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        placeButton = button(location.name);
        dateButton = button("Today");
        controls.addView(placeButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams dateParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        dateParams.leftMargin = dp(10);
        controls.addView(dateButton, dateParams);
        content.addView(controls);
        placeButton.setOnClickListener(v -> showLocationOptions());
        dateButton.setOnClickListener(v -> showDatePicker());

        TextView countersTitle = text("YOUR HOUR NOTES", 12, MUTED, true);
        countersTitle.setLetterSpacing(.12f);
        LinearLayout.LayoutParams countersTitleParams = params(-1, -2);
        countersTitleParams.topMargin = dp(18);
        countersTitleParams.bottomMargin = dp(7);
        content.addView(countersTitle, countersTitleParams);
        counterRow = new LinearLayout(this);
        counterRow.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(counterRow, params(-1, dp(60)));

        alertsButton = button("Enable hora alerts");
        LinearLayout.LayoutParams alertsParams = params(-1, dp(44));
        alertsParams.topMargin = dp(10);
        content.addView(alertsButton, alertsParams);
        alertsButton.setOnClickListener(v -> enableAlerts());
        updateAlertsButton();
    }

    private void showMainMenu(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Screensaver mode");
        menu.setOnMenuItemClickListener(item -> {
            startActivity(new Intent(this, ScreensaverActivity.class));
            return true;
        });
        menu.show();
    }

    private void renderHours() {
        if (content == null || location == null) return;
        int priorScrollY = scrollContainer.getScrollY();
        while (content.getChildCount() > STATIC_CHILD_COUNT) content.removeViewAt(STATIC_CHILD_COUNT);
        placeButton.setText(location.name);
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault());
        dateFormat.setTimeZone(TimeZone.getDefault());
        dateButton.setText(dateFormat.format(selectedDay.getTime()));
        updateCounters();
        updateAlertsButton();

        List<HourSegment> periods;
        try {
            periods = HoraEngine.forDate(location,
                    selectedDay.get(Calendar.YEAR), selectedDay.get(Calendar.MONTH), selectedDay.get(Calendar.DAY_OF_MONTH),
                    TimeZone.getDefault());
        } catch (RuntimeException error) {
            content.addView(text("Sunrise and sunset could not be calculated for this date.", 16, MUTED, false));
            return;
        }

        HourSegment firstDay = null;
        HourSegment lastDay = null;
        activeHoraRow = null;
        long now = System.currentTimeMillis();
        HourSegment current = null;
        Calendar currentPlanetaryDate = HoraEngine.planetaryDateAt(location, now, TimeZone.getDefault());
        boolean selectedToday = sameCalendarDate(selectedDay, currentPlanetaryDate);
        for (HourSegment period : periods) {
            if (!period.special && period.daytime) {
                if (firstDay == null) firstDay = period;
                lastDay = period;
            }
        }
        if (selectedToday) current = HoraEngine.currentHora(location, now, TimeZone.getDefault());

        if (firstDay != null && lastDay != null) {
            TextView sunTimes = text("Sunrise  " + formatTime(firstDay.startMillis)
                    + "       Sunset  " + formatTime(lastDay.endMillis), 14, MUTED, false);
            LinearLayout.LayoutParams sunParams = params(-1, -2);
            sunParams.topMargin = dp(16);
            sunParams.bottomMargin = dp(10);
            content.addView(sunTimes, sunParams);
        }

        if (current != null) {
            LinearLayout currentCard = new LinearLayout(this);
            currentCard.setOrientation(LinearLayout.VERTICAL);
            currentCard.setPadding(dp(16), dp(12), dp(16), dp(12));
            currentCard.setBackgroundColor(SURFACE);
            currentCard.addView(text("NOW · " + current.name, 20, ACCENT, true));
            TextView ends = text("This hora ends at " + formatTime(current.endMillis), 14, TEXT, false);
            LinearLayout.LayoutParams endsParams = params(-1, -2);
            endsParams.topMargin = dp(3);
            currentCard.addView(ends, endsParams);
            LinearLayout.LayoutParams cardParams = params(-1, -2);
            cardParams.bottomMargin = dp(14);
            content.addView(currentCard, cardParams);
        }

        TextView heading = text("TODAY'S HORA AND KAALAM WINDOWS", 12, MUTED, true);
        heading.setLetterSpacing(.08f);
        LinearLayout.LayoutParams headingParams = params(-1, -2);
        headingParams.bottomMargin = dp(8);
        content.addView(heading, headingParams);
        boolean nightStartSpacerAdded = false;
        for (HourSegment period : periods) {
            if (!period.special && !period.daytime && !nightStartSpacerAdded) {
                View spacer = new View(this);
                content.addView(spacer, params(1, dp(12)));
                nightStartSpacerAdded = true;
            }
            boolean active = samePeriod(period, current);
            View row = hourRow(period, active);
            content.addView(row);
            if (active) activeHoraRow = row;
        }
        scrollContainer.post(() -> {
            if (!initialSchedulePositioned && activeHoraRow != null) {
                scrollContainer.scrollTo(0, Math.max(0, activeHoraRow.getTop() - dp(120)));
                initialSchedulePositioned = true;
            } else {
                scrollContainer.scrollTo(0, priorScrollY);
            }
        });
    }

    private View hourRow(HourSegment segment, boolean current) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(11), dp(14), dp(11));
        row.setBackgroundColor(current ? Color.rgb(238, 211, 168) : SURFACE);
        LinearLayout.LayoutParams rowParams = params(-1, -2);
        rowParams.bottomMargin = dp(3);
        row.setLayoutParams(rowParams);

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView name = text(segment.name, 15,
                current ? Color.rgb(44, 33, 24) : (segment.special ? ACCENT : TEXT), current || segment.special);
        TextView span = text(segment.daytime ? "Day span" : "Night span", 12,
                current ? Color.rgb(74, 57, 40) : MUTED, current);
        labels.addView(name);
        labels.addView(span);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));

        TextView times = text(formatTime(segment.startMillis) + " – " + formatTime(segment.endMillis), 14,
                current ? Color.rgb(44, 33, 24) : TEXT, current);
        times.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(times);
        return row;
    }

    private void showLocationOptions() {
        new AlertDialog.Builder(this).setTitle("Location")
                .setItems(new String[]{"Search offline city list", "Enter coordinates"}, (dialog, which) -> {
                    if (which == 0) showPlacePicker();
                    else showCoordinateEntry();
                }).setNegativeButton("Cancel", null).show();
    }

    private void showPlacePicker() {
        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("Search city or country");
        search.setPadding(dp(16), dp(8), dp(16), dp(8));
        ListView list = new ListView(this);
        ArrayAdapter<PlaceChoice> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, places);
        list.setAdapter(adapter);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.addView(search);
        box.addView(list, new LinearLayout.LayoutParams(-1, dp(420)));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Offline city list")
                .setView(box).setNegativeButton("Cancel", null).create();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.getFilter().filter(s);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        list.setOnItemClickListener((parent, view, position, id) -> {
            location = adapter.getItem(position).toLocation();
            LocationStore.save(this, location);
            if (showingCurrentPlanetaryDay) {
                selectedDay = HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), TimeZone.getDefault());
            }
            dialog.dismiss();
            observedHora = HoraEngine.currentHora(location, System.currentTimeMillis(), TimeZone.getDefault());
            HoraAlarmScheduler.scheduleNext(this);
            renderHours();
        });
        dialog.show();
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
                location = saved;
                LocationStore.save(this, location);
                if (showingCurrentPlanetaryDay) {
                    selectedDay = HoraEngine.planetaryDateAt(location, System.currentTimeMillis(), TimeZone.getDefault());
                }
                observedHora = HoraEngine.currentHora(location, System.currentTimeMillis(), TimeZone.getDefault());
                HoraAlarmScheduler.scheduleNext(this);
                dialog.dismiss();
                renderHours();
            } catch (RuntimeException error) {
                Toast.makeText(this, error.getMessage() == null ? "Check the location values" : error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }));
        dialog.show();
    }

    private void showDatePicker() {
        DatePickerDialog dialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            showingCurrentPlanetaryDay = false;
            selectedDay.set(year, month, dayOfMonth, 12, 0, 0);
            selectedDay.set(Calendar.MILLISECOND, 0);
            renderHours();
        }, selectedDay.get(Calendar.YEAR), selectedDay.get(Calendar.MONTH), selectedDay.get(Calendar.DAY_OF_MONTH));
        dialog.show();
    }

    private void updateAutomaticPlanetaryDate() {
        if (!showingCurrentPlanetaryDay) return;
        Calendar nowPlanetaryDate = HoraEngine.planetaryDateAt(
                location, System.currentTimeMillis(), TimeZone.getDefault());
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
                        fields[4].equalsIgnoreCase("N"), fields[3], fields[5].equalsIgnoreCase("E")));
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
        try {
            totals = db.totals();
        } finally {
            db.close();
        }
        int[] colors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169),
                Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        int[] textColors = {Color.WHITE, Color.WHITE, Color.WHITE, Color.rgb(33, 27, 22)};
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            TextView value = text(TrackerDatabase.LABELS[i] + "\n" + totals[i], 12, textColors[i], true);
            value.setGravity(Gravity.CENTER);
            value.setBackgroundColor(colors[i]);
            LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, -1, 1);
            if (i > 0) cell.leftMargin = dp(4);
            counterRow.addView(value, cell);
        }
    }

    private void updateAlertsButton() {
        if (alertsButton == null) return;
        boolean exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || ((AlarmManager) getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
        boolean notifications = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        alertsButton.setText(exact && notifications ? "Hora alerts enabled" : "Enable hora alerts");
    }

    private void enableAlerts() {
        HoraNotification.createChannel(this);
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
                startActivityForResult(settings, REQUEST_EXACT_ALARM);
                return;
            }
        }
        HoraAlarmScheduler.scheduleNext(this);
        updateAlertsButton();
    }

    private void handleForegroundHoraChange() {
        HourSegment current = HoraEngine.currentHora(location, System.currentTimeMillis(), TimeZone.getDefault());
        if (current != null && observedHora != null && current.startMillis != observedHora.startMillis) {
            showHoraPrompt(observedHora);
        }
        observedHora = current;
    }

    private void openPromptFromIntent(Intent intent) {
        if (intent != null && HoraAlertReceiver.ACTION_OPEN_PROMPT.equals(intent.getAction())) {
            showHoraPrompt(HoraAlertReceiver.fromIntent(intent));
        }
    }

    private void showHoraPrompt(HourSegment ended) {
        if (ended.endMillis == lastPromptedEndMillis) return;
        lastPromptedEndMillis = ended.endMillis;
        if (horaDialog != null && horaDialog.isShowing()) return;
        playReminder();
        stagedEvents.clear();
        stagedTotals.clear();
        pendingPopupTaps.clear();
        stagedButtons.clear();

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(18), dp(4), dp(18), dp(2));
        panel.addView(text("" + ended.name + " hora · " + formatTime(ended.startMillis)
                + "–" + formatTime(ended.endMillis), 14, MUTED, false));
        int[] colors = {Color.rgb(190, 57, 57), Color.rgb(51, 105, 169),
                Color.rgb(62, 129, 70), Color.rgb(206, 174, 57)};
        int[] textColors = {Color.WHITE, Color.WHITE, Color.WHITE, Color.rgb(33, 27, 22)};
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            final String category = TrackerDatabase.CATEGORIES[i];
            Button action = new Button(this);
            action.setAllCaps(false);
            action.setTextColor(textColors[i]);
            action.setBackgroundTintList(android.content.res.ColorStateList.valueOf(colors[i]));
            LinearLayout.LayoutParams actionParams = params(-1, dp(50));
            actionParams.topMargin = dp(7);
            panel.addView(action, actionParams);
            stagedButtons.put(category, action);
            action.setOnClickListener(view -> handlePopupTap(category, ended.endMillis));
            updateStagedButton(category);
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("How did the last hour go?")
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
            stagedButtons.clear();
            horaDialog = null;
        });
        dialog.show();
    }

    private void handlePopupTap(String category, long horaEndMillis) {
        long now = System.currentTimeMillis();
        PendingPopupTap previous = pendingPopupTaps.get(category);
        if (previous != null && now - previous.tappedAtMillis <= DOUBLE_TAP_MS) {
            tapHandler.removeCallbacks(previous.commit);
            pendingPopupTaps.remove(category);
            stage(category, -1, now / 1000L);
            return;
        }
        PendingPopupTap current = new PendingPopupTap(now, () -> {
            if (pendingPopupTaps.get(category) == null
                    || pendingPopupTaps.get(category).tappedAtMillis != now) return;
            pendingPopupTaps.remove(category);
            stage(category, 1, now / 1000L);
        });
        current.horaEndMillis = horaEndMillis;
        pendingPopupTaps.put(category, current);
        tapHandler.postDelayed(current.commit, DOUBLE_TAP_MS);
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
        stagedEvents.add(new StagedEvent(category, delta, eventSeconds));
        stagedTotals.put(category, stagedTotals.getOrDefault(category, 0) + delta);
        updateStagedButton(category);
    }

    private void updateStagedButton(String category) {
        Button button = stagedButtons.get(category);
        if (button == null) return;
        int index = -1;
        for (int i = 0; i < TrackerDatabase.CATEGORIES.length; i++) {
            if (TrackerDatabase.CATEGORIES[i].equals(category)) index = i;
        }
        int value = stagedTotals.getOrDefault(category, 0);
        String suffix = value == 0 ? "" : String.format(Locale.ROOT, "  (%+d staged)", value);
        button.setText(TrackerDatabase.LABELS[index] + suffix);
    }

    private void savePopupEvents(HourSegment ended) {
        if (stagedEvents.isEmpty()) return;
        TrackerDatabase db = new TrackerDatabase(this);
        try {
            for (StagedEvent event : stagedEvents) {
                db.append(event.category, event.delta, TrackerDatabase.SOURCE_POPUP, ended, event.eventSeconds);
            }
        } finally {
            db.close();
        }
        TrackerWidgetProvider.updateAll(this);
        renderHours();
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
        SimpleDateFormat format = new SimpleDateFormat("h:mm a", Locale.getDefault());
        format.setTimeZone(TimeZone.getDefault());
        return format.format(time);
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(TEXT);
        button.setAllCaps(false);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SURFACE));
        return button;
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

        PlaceChoice(String label, String latitude, boolean northSouth, String longitude, boolean eastWest) {
            this.label = label;
            this.latitude = latitude;
            this.northSouth = northSouth;
            this.longitude = longitude;
            this.eastWest = eastWest;
        }

        TrackerLocation toLocation() {
            return new TrackerLocation(label,
                    TrackerLocation.fromDdm(latitude, northSouth),
                    TrackerLocation.fromDdm(longitude, eastWest));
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
