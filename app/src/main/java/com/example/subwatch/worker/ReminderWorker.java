package com.example.subwatch.worker;

import android.Manifest;
import android.app.Application;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavDeepLinkBuilder;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.AmountFormatter;
import com.example.subwatch.domain.ReminderSelector;
import com.example.subwatch.notification.NotificationChannelHelper;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;
import java.util.Locale;

/**
 * Daily background worker executing reminder logic (D3, D6, RG6, RG7, F9, F10, F11).
 * Recalculates overdue subscriptions, selects reminders, posts notifications,
 * updates last_notified_due, and reschedules itself for the next day.
 */
public class ReminderWorker extends Worker {

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();

        // Ensure notification channel exists (API 26+)
        NotificationChannelHelper.createChannel(context);

        SubscriptionRepository repository = SubscriptionRepository.getInstance(
                (Application) context.getApplicationContext()
        );
        Clock clock = Clock.systemDefaultZone();

        // 1. Recalculate passed due dates synchronously (RG6, D5)
        repository.recalculateOverdueSubscriptionsSync(clock);

        // 2. Load active subscriptions & reminder delay
        SubWatchPreferences prefs = new SubWatchPreferences(context);
        int delayDays = prefs.getReminderDelayDays();
        List<Subscription> activeSubscriptions = repository.getActiveSubscriptionsSync();

        // 3. Select subscriptions that should trigger a reminder (D6, RG7, F9, F11)
        ReminderSelector selector = new ReminderSelector(clock);
        List<ReminderSelector.ReminderCandidate> candidates =
                selector.selectReminders(activeSubscriptions, delayDays);

        // 4. Post notifications if permission granted and enabled
        boolean hasPermission = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasPermission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
        }
        boolean notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled();

        DateTimeFormatter dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                .withLocale(Locale.FRENCH);
        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        for (ReminderSelector.ReminderCandidate candidate : candidates) {
            Subscription sub = candidate.getSubscription();

            if (hasPermission && notificationsEnabled && notificationManager != null) {
                String formattedAmount = AmountFormatter.formatForDisplay(sub.getAmountMinor(), sub.getCurrency());
                String formattedDate = candidate.getDueDate().format(dateFormatter);

                String contentText;
                if (candidate.isTrial()) {
                    // F11: trial ending notification
                    contentText = context.getString(
                            R.string.notif_body_trial,
                            sub.getName(),
                            formattedDate,
                            formattedAmount
                    );
                } else {
                    // F10: regular reminder notification
                    contentText = context.getString(
                            R.string.notif_body_regular,
                            sub.getName(),
                            formattedAmount,
                            formattedDate
                    );
                }

                // F10: Tap opens Fiche with subscriptionId
                Bundle args = new Bundle();
                args.putLong("subscriptionId", sub.getId());
                PendingIntent pendingIntent = new NavDeepLinkBuilder(context)
                        .setGraph(R.navigation.nav_graph)
                        .setDestination(R.id.ficheFragment)
                        .setArguments(args)
                        .createPendingIntent();

                NotificationCompat.Builder builder = new NotificationCompat.Builder(
                        context, NotificationChannelHelper.CHANNEL_ID
                )
                        .setSmallIcon(R.drawable.ic_calendar)
                        .setContentTitle(context.getString(R.string.notif_title_reminder))
                        .setContentText(contentText)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(contentText))
                        .setContentIntent(pendingIntent)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT);

                notificationManager.notify((int) sub.getId(), builder.build());
            }

            // RG7: mark this occurrence as notified in the database
            sub.setLastNotifiedDue(candidate.getDueDate());
            repository.updateSync(sub);
        }

        // 5. Self-reschedule for the next day's reminder time (D3)
        ReminderScheduler.scheduleNextDay(context);

        return Result.success();
    }
}
