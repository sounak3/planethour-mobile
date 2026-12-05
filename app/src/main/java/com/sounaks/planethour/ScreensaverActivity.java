package com.sounaks.planethour;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.Random;

/** Full-screen animated planet view adapted from the original Java ME PlanetHour screen. */
public final class ScreensaverActivity extends Activity {
    private AnimatedPlanetView animatedView;
    private TextView menuButton;
    private PopupWindow menuPopup;
    private boolean menuVisible = true;
    private boolean bottomControlsVisible = true;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        animatedView = new AnimatedPlanetView(this);
        FrameLayout root = new FrameLayout(this);
        root.addView(animatedView, new FrameLayout.LayoutParams(-1, -1));
        menuButton = new TextView(this);
        menuButton.setText("\u2630");
        menuButton.setTextSize(24);
        menuButton.setTextColor(Color.WHITE);
        menuButton.setGravity(Gravity.CENTER);
        menuButton.setContentDescription("Open screensaver menu");
        menuButton.setBackgroundResource(R.drawable.screensaver_menu_button);
        menuButton.setElevation(dp(6));
        FrameLayout.LayoutParams menuParams = new FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP | Gravity.LEFT);
        menuParams.leftMargin = dp(16);
        menuParams.topMargin = dp(20);
        root.addView(menuButton, menuParams);
        menuButton.setOnClickListener(view -> showControlsMenu());
        animatedView.setDoubleTapListener(this::toggleScreenControls);
        setContentView(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomControlsVisible) showBottomControls();
        else hideSystemBars();
        if (animatedView != null) animatedView.resumeAnimation();
    }

    @Override
    protected void onPause() {
        if (animatedView != null) animatedView.pauseAnimation();
        super.onPause();
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 19) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    private void showBottomControls() {
        if (Build.VERSION.SDK_INT >= 19) {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        }
    }

    private void toggleScreenControls() {
        menuVisible = !menuVisible;
        bottomControlsVisible = menuVisible;
        menuButton.setVisibility(menuVisible ? View.VISIBLE : View.GONE);
        if (bottomControlsVisible) showBottomControls();
        else hideSystemBars();
    }

    private void showControlsMenu() {
        if (menuPopup != null && menuPopup.isShowing()) {
            menuPopup.dismiss();
            return;
        }
        String[] actions = {
                "Main list mode", "Start in this screen", "Background", "Toggle Settings",
                "Reduce text size", "Increase text size", "Scroll text up", "Scroll text down",
                "Help", "Exit PlanetHour"
        };
        if (StartupScreenPreference.isScreensaver(this)) actions[1] += "  ✓";
        LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        items.setPadding(dp(7), dp(7), dp(7), dp(7));
        items.setBackgroundColor(Color.rgb(27, 23, 20));
        for (int index = 0; index < actions.length; index++) {
            final int itemIndex = index;
            TextView item = new TextView(this);
            item.setText(actions[index]);
            item.setTextColor(Color.rgb(248, 241, 231));
            item.setTextSize(15);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPadding(dp(15), 0, dp(12), 0);
            item.setBackgroundColor(Color.rgb(58, 49, 42));
            LinearLayout.LayoutParams itemParams = new LinearLayout.LayoutParams(-1, dp(46));
            itemParams.bottomMargin = dp(4);
            items.addView(item, itemParams);
            item.setOnClickListener(view -> {
                if (menuPopup != null) menuPopup.dismiss();
                runMenuAction(itemIndex);
            });
        }
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(Color.rgb(27, 23, 20));
        scroll.addView(items);
        int availableHeight = getResources().getDisplayMetrics().heightPixels - dp(90);
        items.measure(View.MeasureSpec.makeMeasureSpec(dp(292), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(availableHeight, View.MeasureSpec.AT_MOST));
        int menuHeight = Math.max(dp(48), Math.min(items.getMeasuredHeight(), availableHeight));
        menuPopup = new PopupWindow(scroll, dp(292), menuHeight, true);
        menuPopup.setBackgroundDrawable(new ColorDrawable(Color.rgb(27, 23, 20)));
        menuPopup.setOutsideTouchable(true);
        menuPopup.setElevation(dp(12));
        menuPopup.showAsDropDown(menuButton, 0, dp(6));
    }

    private void runMenuAction(int index) {
        switch (index) {
            case 0: finish(); break;
            case 1:
                StartupScreenPreference.select(this, true);
                Toast.makeText(this, "PlanetHour will open in screensaver mode", Toast.LENGTH_SHORT).show();
                break;
            case 2: showBackgroundMenu(); break;
            case 3: showSettings(); break;
            case 4: animatedView.changeTextSize(-1); break;
            case 5: animatedView.changeTextSize(1); break;
            case 6: animatedView.scrollText(-1); break;
            case 7: animatedView.scrollText(1); break;
            case 8: showHelp(); break;
            case 9:
                finishAffinity();
                break;
            default: break;
        }
    }

    private void showPlanetAboutMenu() {
        new AlertDialog.Builder(this).setTitle("About Planets")
                .setItems(new String[]{"Day planet", "Hour planet", "Next / Hindu planet"}, (dialog, choice) -> {
                    if (choice == 0) showPlanetInfo("Day planet", animatedView.dayRulerName());
                    else if (choice == 1) showPlanetInfo("Hour planet", animatedView.currentPlanetName());
                    else showPlanetInfo("Next planet", animatedView.nextPlanetName());
                }).setNegativeButton("Back", null).show();
    }

    private void showBackgroundMenu() {
        String[] backgrounds = {"Classic stars", "Milky Way", "Deep Space", "Infrared Galaxy"};
        backgrounds[animatedView.getBackgroundStyle()] += "  ✓";
        new AlertDialog.Builder(this).setTitle("Background")
                .setItems(backgrounds, (dialog, choice) -> animatedView.setBackgroundStyle(choice))
                .setNegativeButton("Back", null).show();
    }

    private void showPlanetInfo(String title, String name) {
        PlanetInfoDialog.show(this, title + ": " + name, name);
    }

    private void showHelp() {
        startActivity(new android.content.Intent(this, HelpActivity.class));
    }

    private void showSettings() {
        new AlertDialog.Builder(this).setTitle("Screensaver settings")
                .setItems(new String[]{
                        "Animation: " + (animatedView.isAnimationEnabled() ? "On" : "Off"),
                        "Planet text: " + (animatedView.isTextVisible() ? "On" : "Off"),
                        "Hindu planet art: " + (animatedView.isHinduPlanetVisible() ? "On" : "Off"),
                        "Planet tap info: " + (animatedView.isPlanetTapInfoEnabled() ? "On" : "Off"),
                        "Planet switch duration: " + animatedView.getAlternationDurationSeconds() + " seconds"
                }, (dialog, choice) -> {
                    if (choice == 0) animatedView.toggleAnimation();
                    else if (choice == 1) animatedView.toggleText();
                    else if (choice == 2) animatedView.toggleHinduPlanet();
                    else if (choice == 3) animatedView.togglePlanetTapInfo();
                    else if (choice == 4) showAlternationDurationMenu();
                }).setNegativeButton("Close", null).show();
    }

    private void showAlternationDurationMenu() {
        String[] choices = new String[10];
        for (int i = 0; i < choices.length; i++) choices[i] = (i + 1) + (i == 0 ? " second" : " seconds");
        new AlertDialog.Builder(this).setTitle("Planet switch duration")
                .setSingleChoiceItems(choices, animatedView.getAlternationDurationSeconds() - 1,
                        (dialog, choice) -> {
                            animatedView.setAlternationDurationSeconds(choice + 1);
                            dialog.dismiss();
                        }).setNegativeButton("Back", null).show();
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + .5f);
    }

    private static final class AnimatedPlanetView extends View {
        static final int BACKGROUND_LEGACY = 0;
        static final int BACKGROUND_MILKY_WAY = 1;
        static final int BACKGROUND_DEEP_SPACE = 2;
        static final int BACKGROUND_INFRARED_GALAXY = 3;
        private static final long FRAME_MS = 50L;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Activity activity;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint skyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path milkyBandPath = new Path();
        private final Path milkyDustPath = new Path();
        private final Path infraredNebulaPath = new Path();
        private final Bitmap stars;
        private final Bitmap earthSun;
        private final Bitmap earthMoon;
        private final Bitmap earthSunWithoutSun;
        private final Bitmap earthMoonWithoutMoon;
        private final Bitmap[] planets = new Bitmap[7];
        private Bitmap portraitSaturn;
        private final Bitmap[] hinduPlanets = new Bitmap[4];
        private final Star[] milkyStars = new Star[520];
        private final Star[] deepStars = new Star[210];
        private static final int[] STAR_COLORS = {
                Color.rgb(232, 239, 255), Color.rgb(190, 211, 245), Color.rgb(255, 231, 202)
        };
        private final Runnable animation = new Runnable() {
            @Override public void run() {
                if (!paused) {
                    long now = System.currentTimeMillis();
                    if (motionEnabled) frame++;
                    boolean scheduleChanged = now - lastScheduleUpdate >= 30_000L;
                    if (scheduleChanged) updateSchedule();
                    boolean needsHinduAlternation = hinduPlanetVisible
                            && (!activeSpecials.isEmpty() || !nextSpecials.isEmpty());
                    if (motionEnabled || scheduleChanged || needsHinduAlternation) invalidate();
                    long delay = motionEnabled ? FRAME_MS : 5_000L;
                    if (!motionEnabled && needsHinduAlternation) {
                        long phaseMillis = alternationDurationSeconds * 1_000L;
                        delay = phaseMillis - now % phaseMillis;
                    }
                    handler.postDelayed(this, delay);
                }
            }
        };
        private TrackerLocation location;
        private HourSegment current;
        private HourSegment dayRuler;
        private HourSegment next;
        private final List<HourSegment> activeSpecials = new java.util.ArrayList<>();
        private final List<HourSegment> nextSpecials = new java.util.ArrayList<>();
        private Calendar planetaryDate;
        private long lastScheduleUpdate;
        private long frame;
        private boolean paused = true;
        private boolean motionEnabled = true;
        private boolean textVisible = true;
        private boolean hinduPlanetVisible;
        private boolean planetTapInfoEnabled = true;
        private int alternationDurationSeconds = 3;
        private float textScale = 1f;
        private float textVerticalOffset;
        private float downX;
        private float downY;
        private float lastTapX;
        private float lastTapY;
        private long lastTapTime;
        private Runnable pendingPlanetTap;
        private RectF dayPlanetTapBounds;
        private RectF currentPlanetTapBounds;
        private RectF nextPlanetTapBounds;
        private String dayPlanetTapName;
        private String currentPlanetTapName;
        private String nextPlanetTapName;
        private Runnable doubleTapListener;
        private int starDirectionX = 1;
        private int starDirectionY;
        private int backgroundStyle = BACKGROUND_LEGACY;
        private float cachedBackgroundWidth = -1f;
        private float cachedBackgroundHeight = -1f;
        private Shader milkyBandShader;
        private Shader infraredNebulaShader;
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        private final SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());

        AnimatedPlanetView(Activity activity) {
            super(activity);
            this.activity = activity;
            setBackgroundColor(Color.BLACK);
            setContentDescription("Animated PlanetHour screensaver. Swipe to change the starfield direction. Open the menu for controls.");
            location = LocationStore.load(activity);
            backgroundStyle = activity.getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE)
                    .getInt("background_style", BACKGROUND_LEGACY);
            alternationDurationSeconds = Math.max(1, Math.min(10, activity.getSharedPreferences(
                    "screensaver", android.content.Context.MODE_PRIVATE).getInt("planet_switch_seconds", 3)));
            hinduPlanetVisible = activity.getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE)
                    .getBoolean("hindu_planet_visible", false);
            planetTapInfoEnabled = activity.getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE)
                    .getBoolean("planet_tap_info_enabled", true);
            stars = load(activity, "star.png");
            earthSun = load(activity, "earthsun.png");
            earthMoon = load(activity, "earthmoon.png");
            earthSunWithoutSun = eraseHorizonBody(earthSun);
            earthMoonWithoutMoon = eraseHorizonBody(earthMoon);
            planets[0] = load(activity, "saturn.png");
            if (planets[0] != null) {
                android.graphics.Matrix flip = new android.graphics.Matrix();
                flip.setScale(-1f, 1f);
                portraitSaturn = Bitmap.createBitmap(planets[0], 0, 0,
                        planets[0].getWidth(), planets[0].getHeight(), flip, true);
            }
            planets[1] = load(activity, "jupiter.png");
            planets[2] = load(activity, "mars.png");
            planets[3] = load(activity, "sun.png");
            planets[4] = load(activity, "venus.png");
            planets[5] = load(activity, "mercury.png");
            planets[6] = load(activity, "moon.png");
            hinduPlanets[0] = load(activity, "rahu.png");
            hinduPlanets[1] = load(activity, "gulika.png");
            hinduPlanets[2] = load(activity, "yamag.png");
            hinduPlanets[3] = load(activity, "ketu.png");
            Random random = new Random(7112026L);
            for (int i = 0; i < milkyStars.length; i++) {
                float x = random.nextFloat();
                float y = i < 360
                        ? .5f - .23f * (x - .5f) + (random.nextFloat() - .5f) * .30f
                        : random.nextFloat();
                milkyStars[i] = new Star(x, Math.max(0f, Math.min(.999f, y)),
                        .35f + random.nextFloat() * 1.3f, 90 + random.nextInt(166), random.nextInt(3));
            }
            for (int i = 0; i < deepStars.length; i++) {
                deepStars[i] = new Star(random.nextFloat(), random.nextFloat(),
                        .3f + random.nextFloat() * .9f, 85 + random.nextInt(166), random.nextInt(3));
            }
            timeFormat.applyPattern(TimeDisplaySettings.is24Hour(activity) ? "HH:mm" : "hh:mm a");
            timeFormat.setTimeZone(location.zone());
            dateFormat.setTimeZone(location.zone());
            updateSchedule();
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            paused = false;
            startFrameLoop();
        }

        @Override protected void onDetachedFromWindow() {
            paused = true;
            handler.removeCallbacks(animation);
            super.onDetachedFromWindow();
        }

        void pauseAnimation() {
            paused = true;
            handler.removeCallbacks(animation);
        }

        void resumeAnimation() {
            if (paused) {
                paused = false;
                startFrameLoop();
            }
        }

        private void startFrameLoop() {
            handler.removeCallbacks(animation);
            handler.post(animation);
        }

        boolean isAnimationEnabled() { return motionEnabled; }
        boolean isTextVisible() { return textVisible; }
        boolean isHinduPlanetVisible() { return hinduPlanetVisible; }
        boolean isPlanetTapInfoEnabled() { return planetTapInfoEnabled; }
        void toggleAnimation() { motionEnabled = !motionEnabled; invalidate(); startFrameLoop(); }
        void toggleText() { textVisible = !textVisible; invalidate(); }
        void toggleHinduPlanet() {
            hinduPlanetVisible = !hinduPlanetVisible;
            getContext().getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE).edit()
                    .putBoolean("hindu_planet_visible", hinduPlanetVisible).apply();
            invalidate();
            startFrameLoop();
        }
        void togglePlanetTapInfo() {
            planetTapInfoEnabled = !planetTapInfoEnabled;
            getContext().getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE).edit()
                    .putBoolean("planet_tap_info_enabled", planetTapInfoEnabled).apply();
        }
        int getAlternationDurationSeconds() { return alternationDurationSeconds; }
        void setAlternationDurationSeconds(int seconds) {
            alternationDurationSeconds = Math.max(1, Math.min(10, seconds));
            getContext().getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE).edit()
                    .putInt("planet_switch_seconds", alternationDurationSeconds).apply();
            invalidate();
            startFrameLoop();
        }
        void setBackgroundStyle(int style) {
            if (style < BACKGROUND_LEGACY || style > BACKGROUND_INFRARED_GALAXY) return;
            backgroundStyle = style;
            getContext().getSharedPreferences("screensaver", android.content.Context.MODE_PRIVATE).edit()
                    .putInt("background_style", style).apply();
            invalidate();
        }
        int getBackgroundStyle() { return backgroundStyle; }
        void setDoubleTapListener(Runnable listener) { doubleTapListener = listener; }
        void changeTextSize(int amount) { textScale = Math.max(.75f, Math.min(1.5f, textScale + amount * .1f)); invalidate(); }
        void scrollText(int direction) { textVerticalOffset = Math.max(-dp(72), Math.min(dp(72), textVerticalOffset + direction * dp(18))); invalidate(); }
        String dayRulerName() { return dayRuler == null ? "Planet" : dayRuler.name; }
        String currentPlanetName() {
            HourSegment special = selectedSpecial(activeSpecials);
            if (special != null) return special.name;
            return current == null ? "Planet" : current.name;
        }
        String nextPlanetName() {
            HourSegment special = selectedSpecial(nextSpecials);
            if (special != null) return special.name;
            return next == null ? "Planet" : next.name;
        }

        private HourSegment selectedSpecial(List<HourSegment> specials) {
            if (!hinduPlanetVisible || specials == null || specials.isEmpty()) return null;
            long phaseMillis = alternationDurationSeconds * 1_000L;
            long phase = (System.currentTimeMillis() / phaseMillis) % (specials.size() + 1L);
            return phase == 0L ? null : specials.get((int) phase - 1);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                float threshold = dp(32);
                if (Math.max(Math.abs(dx), Math.abs(dy)) >= threshold) {
                    cancelPendingPlanetTap();
                    lastTapTime = 0L;
                    if (Math.abs(dx) > Math.abs(dy) * 1.25f) {
                        starDirectionX = dx > 0 ? 1 : -1;
                        starDirectionY = 0;
                    } else if (Math.abs(dy) > Math.abs(dx) * 1.25f) {
                        starDirectionX = 0;
                        starDirectionY = dy > 0 ? 1 : -1;
                    } else {
                        starDirectionX = dx > 0 ? 1 : -1;
                        starDirectionY = dy > 0 ? 1 : -1;
                    }
                    invalidate();
                } else {
                    long eventTime = event.getEventTime();
                    float tapDistanceX = event.getX() - lastTapX;
                    float tapDistanceY = event.getY() - lastTapY;
                    if (lastTapTime > 0L && eventTime - lastTapTime <= 350L
                            && Math.hypot(tapDistanceX, tapDistanceY) <= dp(48)) {
                        cancelPendingPlanetTap();
                        lastTapTime = 0L;
                        if (doubleTapListener != null) doubleTapListener.run();
                    } else {
                        lastTapTime = eventTime;
                        lastTapX = event.getX();
                        lastTapY = event.getY();
                        schedulePlanetTapInfo(event.getX(), event.getY());
                    }
                }
                return true;
            }
            return true;
        }

        private void schedulePlanetTapInfo(float x, float y) {
            if (!planetTapInfoEnabled) return;
            String name = planetAt(x, y);
            if (name == null) return;
            cancelPendingPlanetTap();
            pendingPlanetTap = () -> {
                pendingPlanetTap = null;
                if (planetTapInfoEnabled) PlanetInfoDialog.show(activity, "About " + name, name);
            };
            handler.postDelayed(pendingPlanetTap, 350L);
        }

        private String planetAt(float x, float y) {
            if (nextPlanetTapBounds != null && nextPlanetTapBounds.contains(x, y)) return nextPlanetTapName;
            if (currentPlanetTapBounds != null && currentPlanetTapBounds.contains(x, y)) return currentPlanetTapName;
            if (dayPlanetTapBounds != null && dayPlanetTapBounds.contains(x, y)) return dayPlanetTapName;
            return null;
        }

        private void cancelPendingPlanetTap() {
            if (pendingPlanetTap != null) {
                handler.removeCallbacks(pendingPlanetTap);
                pendingPlanetTap = null;
            }
        }

        private void updateSchedule() {
            long now = System.currentTimeMillis();
            TimeZone zone = location.zone();
            try {
                planetaryDate = HoraEngine.planetaryDateAt(location, now, zone);
                List<HourSegment> planetaryDay = HoraEngine.forDate(location,
                        planetaryDate.get(Calendar.YEAR), planetaryDate.get(Calendar.MONTH),
                        planetaryDate.get(Calendar.DAY_OF_MONTH), zone);
                List<HourSegment> periods = HoraEngine.aroundNow(location, now, zone);
                current = null;
                dayRuler = null;
                next = null;
                activeSpecials.clear();
                nextSpecials.clear();
                for (HourSegment period : planetaryDay) {
                    if (!period.special && period.daytime
                            && (dayRuler == null || period.startMillis < dayRuler.startMillis)) dayRuler = period;
                }
                for (HourSegment period : periods) {
                    if (period.special) {
                        if (isHinduPeriod(period)) {
                            if (now >= period.startMillis && now < period.endMillis) activeSpecials.add(period);
                        }
                        continue;
                    }
                    if (now >= period.startMillis && now < period.endMillis) current = period;
                    else if (period.startMillis > now && (next == null || period.startMillis < next.startMillis)) next = period;
                }
                if (next != null) {
                    for (HourSegment period : periods) {
                        if (period.special && isHinduPeriod(period) && period.startMillis > now
                                && period.startMillis < next.endMillis && period.endMillis > next.startMillis) {
                            nextSpecials.add(period);
                        }
                    }
                    java.util.Collections.sort(nextSpecials, new java.util.Comparator<HourSegment>() {
                        @Override
                        public int compare(HourSegment left, HourSegment right) {
                            return Long.compare(left.startMillis, right.startMillis);
                        }
                    });
                }
            } catch (RuntimeException ignored) {
                planetaryDate = Calendar.getInstance(zone);
                planetaryDate.setTimeInMillis(now);
                current = null;
                dayRuler = null;
                next = null;
                activeSpecials.clear();
                nextSpecials.clear();
            }
            lastScheduleUpdate = now;
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            dayPlanetTapBounds = null;
            currentPlanetTapBounds = null;
            nextPlanetTapBounds = null;
            dayPlanetTapName = null;
            currentPlanetTapName = null;
            nextPlanetTapName = null;
            drawStars(canvas, width, height);

            boolean daytime = current != null && current.daytime;
            boolean sunIsPlanet = isPlanet(dayRuler, "Sun") || isPlanet(current, "Sun") || isPlanet(next, "Sun");
            boolean moonIsPlanet = isPlanet(dayRuler, "Moon") || isPlanet(current, "Moon") || isPlanet(next, "Moon");
            Bitmap horizon = daytime
                    ? (sunIsPlanet ? earthSunWithoutSun : earthSun)
                    : (moonIsPlanet ? earthMoonWithoutMoon : earthMoon);
            boolean portrait = width < height;
            drawHorizon(canvas, horizon, width, height, portrait);

            float headerCenter = width / 2f + dp(28);
            float headerWidth = Math.max(dp(100), width - dp(100));
            if (planetaryDate != null) {
                String dateAndTime = dateFormat.format(planetaryDate.getTime()) + ", "
                        + timeFormat.format(System.currentTimeMillis()).toLowerCase(Locale.getDefault());
                drawFitText(canvas, dateAndTime, headerCenter,
                        dp(34), dp(15), Color.WHITE, true, headerWidth);
            }
            drawFitText(canvas, location.name, headerCenter, dp(57), dp(13), Color.LTGRAY, false, headerWidth);

            if (dayRuler != null) {
                float referenceSize = portrait ? Math.min(width * .34f, height * .25f) * 1.1f
                        : Math.min(width * .25f, height * .43f);
                float daySize = referenceSize * 1.2f;
                float visibleWidth = portrait ? .50f : .52f;
                float visibleHeight = portrait ? .75f : .70f;
                float dayX = portrait ? -daySize * (1f - visibleWidth)
                        : width - daySize * visibleWidth;
                float dayY = -daySize * (1f - visibleHeight);
                Bitmap dayImage = planets[planetIndex(dayRuler.name)];
                if (dayImage != null) {
                    dayPlanetTapBounds = new RectF(dayX, dayY, dayX + daySize, dayY + daySize);
                    dayPlanetTapName = dayRuler.name;
                    if (portrait && "Saturn".equalsIgnoreCase(dayRuler.name) && portraitSaturn != null) {
                        canvas.drawBitmap(portraitSaturn, null, dayPlanetTapBounds, paint);
                    } else {
                        canvas.drawBitmap(dayImage, null, dayPlanetTapBounds, paint);
                    }
                }
                if (portrait) {
                    float labelX = daySize * visibleWidth + dp(4);
                    float labelY = daySize * visibleHeight + dp(14);
                    drawFitText(canvas, "Day of " + dayRuler.name, labelX, labelY,
                            dp(14), Color.WHITE, true, Math.max(dp(90), width - labelX - dp(12)), Paint.Align.LEFT);
                    drawFitText(canvas, "until sunrise", labelX, labelY + dp(18),
                            dp(11), Color.LTGRAY, false, Math.max(dp(90), width - labelX - dp(12)), Paint.Align.LEFT);
                } else {
                    float labelX = dayX - dp(4);
                    float labelY = daySize * visibleHeight + dp(14);
                    drawFitText(canvas, "Day of " + dayRuler.name, labelX, labelY,
                            dp(14), Color.WHITE, true, width * .26f, Paint.Align.RIGHT);
                    drawFitText(canvas, "until sunrise", labelX, labelY + dp(18),
                            dp(11), Color.LTGRAY, false, width * .26f, Paint.Align.RIGHT);
                }
            }

            if (current != null) {
                HourSegment activeDisplaySpecial = selectedSpecial(activeSpecials);
                boolean showActiveHindu = activeDisplaySpecial != null;
                int index = showActiveHindu ? hinduPlanetIndex(activeDisplaySpecial.name) : planetIndex(current.name);
                float size = portrait ? Math.min(width * .34f, height * .25f) * 1.1f
                        : Math.min(width * .25f, height * .43f);
                float centerX = portrait ? width * .5f : width * .4f + size / 2f;
                float centerY = height * (portrait ? .45f : .53f)
                        + (float) Math.sin(frame * .035d) * dp(5);
                float pulse = 1f + (float) Math.sin(frame * .04d) * .025f;
                Bitmap planet = showActiveHindu ? hinduPlanets[index] : planets[index];
                if (planet != null) {
                    float drawSize = size * pulse;
                    currentPlanetTapBounds = new RectF(centerX - drawSize / 2f, centerY - drawSize / 2f,
                            centerX + drawSize / 2f, centerY + drawSize / 2f);
                    currentPlanetTapName = showActiveHindu ? activeDisplaySpecial.name : current.name;
                    canvas.drawBitmap(planet, null, currentPlanetTapBounds, paint);
                }
                String centerTitle = showActiveHindu ? activeDisplaySpecial.name : "Hour of " + current.name;
                long boundary = showActiveHindu ? activeDisplaySpecial.endMillis : current.endMillis;
                drawText(canvas, centerTitle, centerX, centerY + size * .76f,
                        dp(20), Color.WHITE, true, Paint.Align.CENTER);
                drawText(canvas, "Ends " + timeFormat.format(boundary), centerX,
                        centerY + size * .76f + dp(26), dp(14), Color.LTGRAY, false, Paint.Align.CENTER);
            }

            if (next != null) {
                float nextSize = portrait
                        ? Math.min(dp(92), Math.min(width * .26f, height * .24f))
                        : Math.min(dp(82), Math.min(height * .24f, width * .12f));
                float nextX;
                if (portrait) {
                    nextX = dp(20);
                } else {
                    float centerPlanetSize = Math.min(width * .25f, height * .43f);
                    float centerPlanetX = width * .4f + centerPlanetSize / 2f;
                    float nextCenterX = centerPlanetX + (width - centerPlanetX) * .75f;
                    nextX = nextCenterX - nextSize / 2f;
                }
                float nextY = portrait ? height * .72f : height * .52f;
                HourSegment nextDisplaySpecial = selectedSpecial(nextSpecials);
                boolean showNextHindu = nextDisplaySpecial != null;
                String nextDisplayName = showNextHindu ? nextDisplaySpecial.name : next.name;
                long nextDisplayStart = showNextHindu ? nextDisplaySpecial.startMillis : next.startMillis;
                Bitmap nextImage = showNextHindu
                        ? hinduPlanets[hinduPlanetIndex(nextDisplaySpecial.name)]
                        : planets[planetIndex(next.name)];
                if (nextImage != null) {
                    nextPlanetTapBounds = new RectF(nextX, nextY, nextX + nextSize, nextY + nextSize);
                    nextPlanetTapName = nextDisplayName;
                    canvas.drawBitmap(nextImage, null, nextPlanetTapBounds, paint);
                }
                if (portrait) {
                    float labelX = nextX + nextSize + dp(12);
                    drawText(canvas, "Next: " + nextDisplayName, labelX, nextY + nextSize * .43f,
                            dp(14), Color.WHITE, true);
                    drawText(canvas, timeFormat.format(nextDisplayStart), labelX,
                            nextY + nextSize * .43f + dp(20), dp(12), Color.LTGRAY, false);
                } else {
                    float labelY = nextY + nextSize + dp(20);
                    drawFitText(canvas, "Next: " + nextDisplayName, nextX + nextSize / 2f,
                            labelY, dp(13), Color.WHITE, true, width * .30f, Paint.Align.CENTER);
                    drawFitText(canvas, timeFormat.format(nextDisplayStart), nextX + nextSize / 2f,
                            labelY + dp(19), dp(11), Color.LTGRAY, false, width * .30f, Paint.Align.CENTER);
                }
            }
        }

        private void drawStars(Canvas canvas, float width, float height) {
            float density = getResources().getDisplayMetrics().density;
            if (backgroundStyle == BACKGROUND_LEGACY) {
                canvas.drawColor(Color.BLACK);
                if (stars == null) return;
                float tile = dp(128);
                float offsetX = wrappedOffset(frame * .7f * density * starDirectionX, tile);
                float offsetY = wrappedOffset(frame * .7f * density * starDirectionY, tile);
                paint.setAlpha(185);
                for (float y = -tile; y < height; y += tile) {
                    for (float x = -tile; x < width; x += tile) {
                        canvas.drawBitmap(stars, null,
                                new RectF(x + offsetX, y + offsetY, x + offsetX + tile, y + offsetY + tile), paint);
                    }
                }
                paint.setAlpha(255);
                return;
            }
            drawProceduralStarfield(canvas, width, height, density);
        }

        private void drawProceduralStarfield(Canvas canvas, float width, float height, float density) {
            boolean milkyWay = backgroundStyle == BACKGROUND_MILKY_WAY;
            boolean infrared = backgroundStyle == BACKGROUND_INFRARED_GALAXY;
            canvas.drawColor(infrared ? Color.rgb(9, 3, 13)
                    : milkyWay ? Color.rgb(3, 5, 13) : Color.rgb(1, 3, 8));
            if (infrared) drawInfraredNebula(canvas, width, height);
            if (milkyWay) {
                ensureBackgroundShaders(width, height);
                milkyBandPath.reset();
                milkyBandPath.moveTo(0, height * .77f);
                milkyBandPath.cubicTo(width * .25f, height * .53f, width * .52f, height * .48f, width, height * .16f);
                milkyBandPath.lineTo(width, height * .42f);
                milkyBandPath.cubicTo(width * .68f, height * .64f, width * .35f, height * .70f, 0, height * .96f);
                milkyBandPath.close();
                skyPaint.setShader(milkyBandShader);
                canvas.drawPath(milkyBandPath, skyPaint);
                skyPaint.setShader(null);
                milkyDustPath.reset();
                milkyDustPath.moveTo(0, height * .79f);
                milkyDustPath.cubicTo(width * .29f, height * .59f, width * .64f, height * .56f, width, height * .29f);
                skyPaint.setColor(0x183C2930);
                canvas.drawPath(milkyDustPath, skyPaint);
                skyPaint.setColor(Color.WHITE);
            }
            Star[] points = milkyWay || infrared ? milkyStars : deepStars;
            float travelX = frame * .7f * density * starDirectionX;
            float travelY = frame * .7f * density * starDirectionY;
            for (int i = 0; i < points.length; i++) {
                Star star = points[i];
                float x = wrappedOffset(star.x * width + travelX, width);
                float y = wrappedOffset(star.y * height + travelY, height);
                starPaint.setColor(STAR_COLORS[star.tint]);
                float twinkle = motionEnabled ? .82f + .18f * (float) Math.sin(frame * .06f + i) : 1f;
                starPaint.setAlpha(Math.min(255, (int) (star.alpha * twinkle)));
                float radius = star.radius * density;
                canvas.drawCircle(x, y, radius, starPaint);
            }
        }

        /** Vector-drawn nebula avoids retaining a large galaxy bitmap in memory. */
        private void drawInfraredNebula(Canvas canvas, float width, float height) {
            float drift = motionEnabled ? (float) Math.sin(frame * .004f) * width * .018f : 0f;
            ensureBackgroundShaders(width, height);
            infraredNebulaPath.reset();
            infraredNebulaPath.moveTo(-width * .1f + drift, height * .76f);
            infraredNebulaPath.cubicTo(width * .16f, height * .28f, width * .64f, height * .34f, width * 1.1f + drift, height * .12f);
            infraredNebulaPath.lineTo(width * 1.1f + drift, height * .64f);
            infraredNebulaPath.cubicTo(width * .64f, height * .87f, width * .25f, height * .62f, -width * .1f + drift, height * .98f);
            infraredNebulaPath.close();
            skyPaint.setShader(infraredNebulaShader);
            canvas.drawPath(infraredNebulaPath, skyPaint);
            skyPaint.setShader(null);
            skyPaint.setStyle(Paint.Style.STROKE);
            skyPaint.setStrokeWidth(Math.max(1f, getResources().getDisplayMetrics().density * 8));
            skyPaint.setColor(0x252D597E);
            canvas.drawPath(infraredNebulaPath, skyPaint);
            skyPaint.setStyle(Paint.Style.FILL);
            skyPaint.setColor(Color.WHITE);
        }

        private void ensureBackgroundShaders(float width, float height) {
            if (width == cachedBackgroundWidth && height == cachedBackgroundHeight) return;
            cachedBackgroundWidth = width;
            cachedBackgroundHeight = height;
            milkyBandShader = new LinearGradient(0, height * .45f, 0, height * .78f,
                    new int[]{0x00395679, 0x27445C7A, 0x394D4566, 0x124A435B, 0x00395679},
                    null, Shader.TileMode.CLAMP);
            infraredNebulaShader = new LinearGradient(0, height * .35f, width * .25f, height * .8f,
                    new int[]{0x00100A20, 0x493A1748, 0x825A1835, 0x754C1830, 0x00301030},
                    null, Shader.TileMode.CLAMP);
        }

        private void drawHorizon(Canvas canvas, Bitmap horizon, float width, float height, boolean portrait) {
            if (horizon == null) return;
            if (portrait) {
                float targetHeight = width * horizon.getHeight() / horizon.getWidth();
                float top = Math.max(height * .56f, height - targetHeight);
                canvas.drawBitmap(horizon, null, new RectF(0, top, width, top + targetHeight), paint);
            } else {
                canvas.save();
                canvas.rotate(90, width / 2f, height / 2f);
                float scale = Math.max(height / horizon.getWidth(), width / horizon.getHeight());
                float drawWidth = horizon.getWidth() * scale;
                float drawHeight = horizon.getHeight() * scale;
                RectF destination = new RectF(width / 2f - drawWidth / 2f,
                        height / 2f - drawHeight / 2f,
                        width / 2f + drawWidth / 2f, height / 2f + drawHeight / 2f);
                canvas.drawBitmap(horizon, null, destination, paint);
                canvas.restore();
            }
        }

        private static Bitmap eraseHorizonBody(Bitmap source) {
            if (source == null) return null;
            Bitmap cleared = source.copy(Bitmap.Config.ARGB_8888, true);
            if (cleared == null) return source;
            Canvas maskCanvas = new Canvas(cleared);
            Paint clearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            clearPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
            // The bundled sunrise/sunset artwork places the Sun/Moon at this relative location.
            maskCanvas.drawCircle(cleared.getWidth() * .80f, cleared.getHeight() * .25f,
                    cleared.getHeight() * .15f, clearPaint);
            clearPaint.setXfermode(null);
            return cleared;
        }

        private static boolean isPlanet(HourSegment segment, String planetName) {
            return segment != null && !segment.special && planetName.equalsIgnoreCase(segment.name);
        }

        private void drawSmallPlanet(Canvas canvas, String name, float x, float y, float size) {
            Bitmap planet = planets[planetIndex(name)];
            if (planet != null) canvas.drawBitmap(planet, null, new RectF(x, y, x + size, y + size), paint);
        }

        private void drawText(Canvas canvas, String text, float x, float baseline, float size,
                              int color, boolean bold) {
            drawText(canvas, text, x, baseline, size, color, bold, Paint.Align.LEFT);
        }

        private void drawText(Canvas canvas, String text, float x, float baseline, float size,
                              int color, boolean bold, Paint.Align align) {
            if (!textVisible) return;
            paint.setColor(color);
            paint.setAlpha(255);
            paint.setTextSize(size * textScale);
            paint.setTextAlign(align);
            paint.setFakeBoldText(bold);
            paint.setShadowLayer(dp(3), 0, dp(1), Color.BLACK);
            canvas.drawText(text, x, baseline + textVerticalOffset, paint);
            paint.clearShadowLayer();
        }

        private void drawFitText(Canvas canvas, String text, float x, float baseline, float size,
                                 int color, boolean bold, float maxWidth) {
            drawFitText(canvas, text, x, baseline, size, color, bold, maxWidth, Paint.Align.CENTER);
        }

        private void drawFitText(Canvas canvas, String text, float x, float baseline, float size,
                                 int color, boolean bold, float maxWidth, Paint.Align align) {
            if (!textVisible || text == null) return;
            float desired = size * textScale;
            paint.setTextSize(desired);
            while (desired > size * textScale * .62f && paint.measureText(text) > maxWidth) {
                desired -= dp(.5f);
                paint.setTextSize(desired);
            }
            drawText(canvas, text, x, baseline, desired / textScale, color, bold, align);
        }

        private float wrappedOffset(float value, float size) {
            return (value % size + size) % size;
        }

        private static boolean isHinduPeriod(HourSegment period) {
            return period.name.startsWith("Rahu") || period.name.startsWith("Gulika")
                    || period.name.startsWith("Yamaganda") || period.name.startsWith("Ketu");
        }

        private static final class Star {
            final float x;
            final float y;
            final float radius;
            final int alpha;
            final int tint;

            Star(float x, float y, float radius, int alpha, int tint) {
                this.x = x;
                this.y = y;
                this.radius = radius;
                this.alpha = alpha;
                this.tint = tint;
            }
        }

        private int dp(float value) {
            return (int) (value * getResources().getDisplayMetrics().density + .5f);
        }

        private static int planetIndex(String name) {
            if ("Jupiter".equalsIgnoreCase(name)) return 1;
            if ("Mars".equalsIgnoreCase(name)) return 2;
            if ("Sun".equalsIgnoreCase(name)) return 3;
            if ("Venus".equalsIgnoreCase(name)) return 4;
            if ("Mercury".equalsIgnoreCase(name)) return 5;
            if ("Moon".equalsIgnoreCase(name)) return 6;
            return 0;
        }

        private static int hinduPlanetIndex(String name) {
            if (name != null && name.startsWith("Gulika")) return 1;
            if (name != null && name.startsWith("Yamaganda")) return 2;
            if (name != null && name.startsWith("Ketu")) return 3;
            return 0;
        }

        private static Bitmap load(Activity activity, String fileName) {
            try (InputStream input = activity.getAssets().open("planets/" + fileName)) {
                return BitmapFactory.decodeStream(input);
            } catch (Exception ignored) {
                return null;
            }
        }
    }
}
