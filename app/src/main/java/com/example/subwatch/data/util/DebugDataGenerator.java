package com.example.subwatch.data.util;

import androidx.annotation.NonNull;

import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.domain.BillingCalculator;
import com.example.subwatch.domain.BillingCycle;
import com.example.subwatch.domain.SubscriptionStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Utility to generate 200 diverse mock subscriptions for debug and performance verification (cahier §6).
 */
public final class DebugDataGenerator {

    private static final String[] BASE_NAMES = {
            "Netflix", "Spotify", "Amazon Prime", "Disney+", "YouTube Premium",
            "Apple Music", "Deezer", "iCloud+", "Google One", "Dropbox",
            "GitHub Copilot", "ChatGPT Plus", "Midjourney", "Claude Pro", "Adobe Creative Cloud",
            "Microsoft 365", "NordVPN", "ExpressVPN", "1Password", "Bitwarden",
            "Notion", "Coursera", "Duolingo Plus", "PlayStation Plus", "Xbox Game Pass",
            "Nintendo Switch Online", "Canal+", "Paramount+", "Le Monde", "The New York Times",
            "Gym Club", "Salle de Sport", "Forfait Mobile 5G", "Fibre Internet", "Audible",
            "Mediapart", "Strava Premium", "Headspace", "Calm", "Figma Pro"
    };

    // Category IDs matching pre-filled categories in AppDatabase (1 to 7)
    private static final long[] CATEGORY_IDS = {1L, 2L, 3L, 4L, 5L, 6L, 7L};

    private static final int[] AMOUNTS_CENTS = {
            299, 499, 699, 899, 999, 1299, 1499, 1799, 1999, 2499, 2999, 4999, 9999
    };

    private static final BillingCycle[] CYCLES = {
            BillingCycle.MONTHLY, BillingCycle.MONTHLY, BillingCycle.MONTHLY,
            BillingCycle.WEEKLY, BillingCycle.QUARTERLY, BillingCycle.YEARLY
    };

    private DebugDataGenerator() {
    }

    @NonNull
    public static List<Subscription> generate200Subscriptions(@NonNull LocalDate today) {
        List<Subscription> list = new ArrayList<>(200);
        Instant now = Instant.now();
        java.time.Clock clock = java.time.Clock.fixed(
                today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant(),
                java.time.ZoneId.systemDefault()
        );
        BillingCalculator calculator = new BillingCalculator(clock);

        for (int i = 0; i < 200; i++) {
            String baseName = BASE_NAMES[i % BASE_NAMES.length];
            int cycleNum = (i / BASE_NAMES.length) + 1;
            String name = cycleNum == 1 ? baseName : baseName + " #" + cycleNum;

            long categoryId = CATEGORY_IDS[i % CATEGORY_IDS.length];
            int amountCents = AMOUNTS_CENTS[i % AMOUNTS_CENTS.length];

            // 170 EUR, 20 USD, 10 GBP
            String currency;
            if (i < 170) {
                currency = "EUR";
            } else if (i < 190) {
                currency = "USD";
            } else {
                currency = "GBP";
            }

            BillingCycle cycle = CYCLES[i % CYCLES.length];

            // Start dates staggered in past
            LocalDate startDate = today.minusDays(10L + (i * 3L));

            boolean isTrial = false;
            LocalDate trialEndDate = null;

            // 5 active trials
            if (i >= 10 && i < 15) {
                isTrial = true;
                trialEndDate = today.plusDays(2L + (i - 10) * 3L);
            }

            LocalDate nextDueDate = isTrial
                    ? calculator.nextDueDateWithTrial(trialEndDate, cycle)
                    : calculator.nextDueDate(startDate, cycle);

            // 180 active, 20 archived
            SubscriptionStatus status = (i >= 180) ? SubscriptionStatus.ARCHIVED : SubscriptionStatus.ACTIVE;
            String notes = (i % 5 == 0) ? "Compte partagé famille #" + (i + 1) : null;

            Subscription sub = new Subscription(
                    name,
                    amountCents,
                    currency,
                    cycle,
                    startDate,
                    nextDueDate,
                    categoryId,
                    isTrial,
                    trialEndDate,
                    status,
                    null,
                    notes,
                    now,
                    now
            );

            list.add(sub);
        }

        return list;
    }
}
