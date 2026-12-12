package com.notifi.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String NAME = "notifi_prefs";
    private static final String KEY_INTERVAL_MINUTES = "interval_minutes";
    private static final String KEY_NOTIFY_ENABLED = "notify_enabled";
    private static final String KEY_DARK_MODE = "dark_mode";

    public static final int DEFAULT_INTERVAL_MINUTES = 30;
    public static final int MIN_INTERVAL_MINUTES = 1;
    public static final int MAX_INTERVAL_MINUTES = 1440;

    private Prefs() {}

    private static SharedPreferences get(Context context) {
        return context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int getIntervalMinutes(Context context) {
        int val = get(context).getInt(KEY_INTERVAL_MINUTES, DEFAULT_INTERVAL_MINUTES);
        return clampInterval(val);
    }

    public static void setIntervalMinutes(Context context, int minutes) {
        get(context).edit().putInt(KEY_INTERVAL_MINUTES, clampInterval(minutes)).apply();
    }

    public static int clampInterval(int minutes) {
        if (minutes < MIN_INTERVAL_MINUTES) return MIN_INTERVAL_MINUTES;
        if (minutes > MAX_INTERVAL_MINUTES) return MAX_INTERVAL_MINUTES;
        return minutes;
    }

    public static boolean isNotifyEnabled(Context context) {
        return get(context).getBoolean(KEY_NOTIFY_ENABLED, true);
    }

    public static void setNotifyEnabled(Context context, boolean enabled) {
        get(context).edit().putBoolean(KEY_NOTIFY_ENABLED, enabled).apply();
    }

    /** Light mode is the default (false). */
    public static boolean isDarkMode(Context context) {
        return get(context).getBoolean(KEY_DARK_MODE, false);
    }

    public static void setDarkMode(Context context, boolean darkMode) {
        get(context).edit().putBoolean(KEY_DARK_MODE, darkMode).apply();
    }

    public static String formatInterval(int minutes) {
        if (minutes >= 60 && minutes % 60 == 0) {
            return (minutes / 60) + "h";
        }
        return minutes + "m";
    }
}
