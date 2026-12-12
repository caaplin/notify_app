package com.notifi.app;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    private static final String NAME = "notifi_prefs";
    private static final String KEY_INTERVAL_MINUTES = "interval_minutes";
    private static final String KEY_NOTIFY_ENABLED = "notify_enabled";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_SNOOZE_LABEL = "snooze_label";

    public static final int DEFAULT_INTERVAL_MINUTES = 30;

    private Prefs() {}

    private static SharedPreferences get(Context context) {
        return context.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public static int getIntervalMinutes(Context context) {
        int val = get(context).getInt(KEY_INTERVAL_MINUTES, DEFAULT_INTERVAL_MINUTES);
        return val < 1 ? DEFAULT_INTERVAL_MINUTES : val;
    }

    public static void setIntervalMinutes(Context context, int minutes) {
        get(context).edit().putInt(KEY_INTERVAL_MINUTES, minutes).apply();
    }

    public static boolean isNotifyEnabled(Context context) {
        return get(context).getBoolean(KEY_NOTIFY_ENABLED, true);
    }

    public static void setNotifyEnabled(Context context, boolean enabled) {
        get(context).edit().putBoolean(KEY_NOTIFY_ENABLED, enabled).apply();
    }

    public static boolean isDarkMode(Context context) {
        return get(context).getBoolean(KEY_DARK_MODE, false);
    }

    public static void setDarkMode(Context context, boolean darkMode) {
        get(context).edit().putBoolean(KEY_DARK_MODE, darkMode).apply();
    }

    public static String getSnoozeLabel(Context context) {
        return get(context).getString(KEY_SNOOZE_LABEL, "");
    }

    public static void setSnoozeLabel(Context context, String label) {
        get(context).edit().putString(KEY_SNOOZE_LABEL, label == null ? "" : label).apply();
    }

    public static String formatInterval(int minutes) {
        if (minutes >= 60 && minutes % 60 == 0) {
            return (minutes / 60) + "H";
        }
        return minutes + "M";
    }
}
