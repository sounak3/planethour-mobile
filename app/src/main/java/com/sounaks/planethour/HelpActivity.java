package com.sounaks.planethour;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.ImageView;

/** The themed, scrollable help and privacy information page. */
public final class HelpActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(ThemeStore.background(this));
        getWindow().setNavigationBarColor(ThemeStore.background(this));
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(ThemeStore.background(this));
        if (android.os.Build.VERSION.SDK_INT >= 21) root.setOnApplyWindowInsetsListener((view, insets) -> {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets safe = insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
                view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            } else view.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets;
        });
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(12), dp(8), dp(12), dp(8)); header.setBackgroundColor(ThemeStore.surface(this));
        ImageView appIcon = new ImageView(this); appIcon.setImageResource(R.mipmap.ic_launcher); appIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE); LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(42), dp(42)); iconParams.leftMargin = dp(6); iconParams.rightMargin = dp(4); header.addView(appIcon, iconParams);
        TextView title = text("PlanetHour", 28, ThemeStore.text(this), true); LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2); tp.leftMargin = dp(8); header.addView(title, tp); header.addView(new Space(this), new LinearLayout.LayoutParams(0, 1, 1)); root.addView(header);
        ScrollView scroll = new ScrollView(this); LinearLayout body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(20), dp(16), dp(20), dp(28));
        addSection(body, "Usage", "Swipe left, right, up, or down in screensaver mode to set the starfield direction. Double-tap anywhere to show or hide the hamburger menu and bottom navigation controls. Tap a planet for its about box when Planet tap info is enabled in Toggle Settings. Use the hamburger menu for screensaver actions, or choose Main list mode to return to the tracker.");
        addSection(body, "Vedic hora and transits", "Vedic hora divides the daylight and nighttime spans between local sunrise and sunset into planetary hours. The ruling planet follows the classical weekday sequence. PlanetHour calculates these periods for the saved location while using the phone’s current timezone.");
        addSection(body, "Gochara system", "Gochara is the Vedic transit system: a planet’s current movement is interpreted relative to a natal reference, usually the Moon sign or birth chart. It is different from hora, which describes the planet ruling a short current time interval. Transits unfold over days, months, or years; horas repeat within each day and night. PlanetHour currently provides hora and kaal timing, not a natal-chart gochara reading.");
        addSection(body, "Privacy Policy", "PlanetHour stores your saved location, calculated schedules, preferences, and score history on this device. It does not send this information to a remote server, use advertising identifiers, cookies, analytics, AdMob, Firebase, Crashlytics, or AppLovin. Online place search contacts a geocoding service only when you request it; the returned place is then stored locally. Notifications, alarms, and internet access are used only for the features you enable. No method of electronic storage is guaranteed to be absolutely secure.");
        addSection(body, "About", "PlanetHour\nVersion 1.0\nCopyright © Sounak Software\nContact: admin@sounaks.com\nWebsite: www.sounaks.com");
        scroll.addView(body); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root);
    }
    private void addSection(LinearLayout body, String heading, String content) { TextView h = text(heading, 19, ThemeStore.accent(this), true); h.setPadding(0, dp(14), 0, dp(6)); body.addView(h); TextView t = text(content, 15, ThemeStore.text(this), false); t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)); t.setLineSpacing(0, 1.15f); body.addView(t); }
    private TextView text(String value, float size, int color, boolean bold) { TextView v = new TextView(this); v.setText(value); v.setTextSize(size); v.setTextColor(color); if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return v; }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
