package com.example.subwatch.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import com.example.subwatch.R;

/**
 * Creates and manages the SubWatch notification channel (required since Android 8 / API 26).
 */
public final class NotificationChannelHelper {

    /** Channel ID used by all SubWatch reminder notifications. */
    public static final String CHANNEL_ID = "subwatch_reminders";

    private NotificationChannelHelper() {}

    /**
     * Creates the notification channel if it does not already exist.
     * Safe to call multiple times.
     */
    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;

        if (manager.getNotificationChannel(CHANNEL_ID) != null) return;

        CharSequence name = context.getString(R.string.notif_channel_name);
        String description = context.getString(R.string.notif_channel_description);

        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                name,
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription(description);
        manager.createNotificationChannel(channel);
    }
}
