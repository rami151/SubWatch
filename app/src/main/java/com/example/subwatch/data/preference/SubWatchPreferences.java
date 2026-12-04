package com.example.subwatch.data.preference;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Manages user preferences in SharedPreferences (F17, D8).
 * Defaults:
 * - reminder delay: 3 days (range 0 to 14)
 * - reminder time: 09:00
 * - default currency: TND (tunable in Settings)
 * - theme: follows the system
 */
public class SubWatchPreferences {

    private static final String PREF_NAME = "subwatch_prefs";

    public static final String KEY_REMINDER_DELAY_DAYS = "reminder_delay_days";
    public static final String KEY_REMINDER_TIME_HOUR = "reminder_time_hour";
    public static final String KEY_REMINDER_TIME_MINUTE = "reminder_time_minute";
    public static final String KEY_DEFAULT_CURRENCY = "default_currency";
    public static final String KEY_THEME_MODE = "theme_mode";

    public static final int DEFAULT_DELAY_DAYS = 3;
    public static final int DEFAULT_TIME_HOUR = 9;
    public static final int DEFAULT_TIME_MINUTE = 0;
    public static final String DEFAULT_CURRENCY = "TND";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_DARK = "dark";
    public static final String THEME_SYSTEM = "system";
    public static final String DEFAULT_THEME = THEME_SYSTEM;

    private final SharedPreferences prefs;

    @androidx.annotation.VisibleForTesting
    protected SubWatchPreferences() {
        this.prefs = null;
    }

    public SubWatchPreferences(@NonNull Context context) {
        Context appCtx = context.getApplicationContext();
        this.prefs = (appCtx != null ? appCtx : context)
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public int getReminderDelayDays() {
        return prefs.getInt(KEY_REMINDER_DELAY_DAYS, DEFAULT_DELAY_DAYS);
    }

    public void setReminderDelayDays(int days) {
        if (days < 0 || days > 14) {
            throw new IllegalArgumentException("Reminder delay must be between 0 and 14 days");
        }
        prefs.edit().putInt(KEY_REMINDER_DELAY_DAYS, days).apply();
    }

    public int getReminderTimeHour() {
        return prefs.getInt(KEY_REMINDER_TIME_HOUR, DEFAULT_TIME_HOUR);
    }

    public int getReminderTimeMinute() {
        return prefs.getInt(KEY_REMINDER_TIME_MINUTE, DEFAULT_TIME_MINUTE);
    }

    public void setReminderTime(int hour, int minute) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Invalid time: " + hour + ":" + minute);
        }
        prefs.edit()
                .putInt(KEY_REMINDER_TIME_HOUR, hour)
                .putInt(KEY_REMINDER_TIME_MINUTE, minute)
                .apply();
    }

    public String getDefaultCurrency() {
        return prefs.getString(KEY_DEFAULT_CURRENCY, DEFAULT_CURRENCY);
    }

    public void setDefaultCurrency(@NonNull String currency) {
        prefs.edit().putString(KEY_DEFAULT_CURRENCY, currency).apply();
    }

    public String getThemeMode() {
        return prefs.getString(KEY_THEME_MODE, DEFAULT_THEME);
    }

    public void setThemeMode(@NonNull String mode) {
        prefs.edit().putString(KEY_THEME_MODE, mode).apply();
    }

    public static void applyTheme(@NonNull String mode) {
        switch (mode) {
            case THEME_LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
            case THEME_DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
            default -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }
}
