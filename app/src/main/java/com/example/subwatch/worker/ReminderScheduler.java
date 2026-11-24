package com.example.subwatch.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.subwatch.data.preference.SubWatchPreferences;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * Schedules and cancels reminder WorkManager tasks (D3, RG13).
 * Uses a self-rescheduling OneTimeWorkRequest with unique work name and REPLACE policy.
 */
public final class ReminderScheduler {

    public static final String UNIQUE_WORK_NAME = "subwatch_daily_reminder";

    private ReminderScheduler() {}

    /**
     * Schedules the initial reminder task if not already scheduled (KEEP policy).
     */
    public static void scheduleInitial(@NonNull Context context) {
        scheduleWork(context, ExistingWorkPolicy.KEEP);
    }

    /**
     * Cancels and reschedules the reminder task when settings change (REPLACE policy, RG13).
     */
    public static void reschedule(@NonNull Context context) {
        scheduleWork(context, ExistingWorkPolicy.REPLACE);
    }

    /**
     * Self-reschedule for the next day called by ReminderWorker upon completion (D3).
     */
    public static void scheduleNextDay(@NonNull Context context) {
        SubWatchPreferences prefs = new SubWatchPreferences(context);
        int hour = prefs.getReminderTimeHour();
        int minute = prefs.getReminderTimeMinute();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime tomorrowTarget = now.plusDays(1)
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0)
                .withNano(0);

        long delayMs = Duration.between(now, tomorrowTarget).toMillis();
        if (delayMs < 0) {
            delayMs = 0;
        }

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request);
    }

    private static void scheduleWork(@NonNull Context context, @NonNull ExistingWorkPolicy policy) {
        SubWatchPreferences prefs = new SubWatchPreferences(context);
        int hour = prefs.getReminderTimeHour();
        int minute = prefs.getReminderTimeMinute();

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime target = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        if (!target.isAfter(now)) {
            target = target.plusDays(1);
        }

        long delayMs = Duration.between(now, target).toMillis();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_WORK_NAME, policy, request);
    }
}
