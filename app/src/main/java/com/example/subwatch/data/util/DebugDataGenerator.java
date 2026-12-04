package com.example.subwatch.data.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.domain.BillingCalculator;
import com.example.subwatch.domain.BillingCycle;
import com.example.subwatch.domain.SubscriptionStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates 15 realistic mock subscriptions tailored to the Tunisian market in TND
 * (rent, Tunisie Télécom / Orange / Ooredoo internet & mobile, STEG, streaming, SaaS)
 * for debug testing.
 */
public final class DebugDataGenerator {

    private static final class Entry {
        final String name;
        final long amountMinor;
        final BillingCycle cycle;
        final long categoryId;
        final int daysOffset;
        final boolean isTrial;
        final boolean archived;
        @Nullable final String notes;

        Entry(String name, long amountMinor, BillingCycle cycle,
              long categoryId, int daysOffset, boolean isTrial, boolean archived, @Nullable String notes) {
            this.name = name;
            this.amountMinor = amountMinor;
            this.cycle = cycle;
            this.categoryId = categoryId;
            this.daysOffset = daysOffset;
            this.isTrial = isTrial;
            this.archived = archived;
            this.notes = notes;
        }
    }

    // Category IDs match AppDatabase pre-populated categories:
    // 1=Vidéo, 2=Musique, 3=Cloud, 4=Logiciels, 5=Éducation, 6=Jeux, 7=Autre.
    // TND uses 3 decimal places (millimes: 1 TND = 1000 minor units).
    private static final Entry[] TEMPLATES = {
            // --- Autre (7L) ---
            new Entry("Loyer Appartement", 950_000L, BillingCycle.MONTHLY, 7L, 0, false, false, "Appartement S+2, virement fin de mois"),
            new Entry("Fibre Optique Tunisie Télécom", 89_900L, BillingCycle.MONTHLY, 7L, 1, false, false, "Offre Waffi Fibre 50 Mbps"),
            new Entry("Box 4G/5G Orange Tunisie", 65_000L, BillingCycle.MONTHLY, 7L, 2, false, false, "Darbox Orange illimité maison"),
            new Entry("Forfait Ooredoo Do! Max", 30_000L, BillingCycle.MONTHLY, 7L, 4, false, false, "Ooredoo 30 Go et appels nationaux"),
            new Entry("Facture Électricité STEG", 145_000L, BillingCycle.QUARTERLY, 7L, 12, false, false, "Estimation trimestrielle compteur STEG"),
            new Entry("Abonnement GlobalNet ADSL", 42_000L, BillingCycle.MONTHLY, 7L, 7, false, true, "Ancienne ligne ADSL résiliée"),

            // --- Vidéo (1L) ---
            new Entry("Shahid VIP", 14_900L, BillingCycle.MONTHLY, 1L, 3, true, false, "Essai Pack Sport et Divertissement"),
            new Entry("Netflix Tunisie", 32_000L, BillingCycle.MONTHLY, 1L, 9, false, false, "Forfait Standard"),
            new Entry("Amazon Prime Video", 15_000L, BillingCycle.MONTHLY, 1L, 18, false, true, "Résilié après la fin de saison"),

            // --- Musique (2L) ---
            new Entry("Spotify Tunisie", 14_500L, BillingCycle.MONTHLY, 2L, 14, false, false, "Compte individuel facturé via opérateur"),
            new Entry("YallaPlay Musique", 4_500L, BillingCycle.WEEKLY, 2L, 5, false, false, "Pass musical hebdomadaire mobile"),

            // --- Cloud (3L) ---
            new Entry("iCloud+ 200 Go", 10_500L, BillingCycle.MONTHLY, 3L, 6, false, false, "Sauvegarde iPhone et photothèque"),

            // --- Logiciels (4L) ---
            new Entry("Antivirus Kaspersky", 65_000L, BillingCycle.YEARLY, 4L, 20, false, false, "Licence annuelle protection 1 PC"),

            // --- Éducation (5L) ---
            new Entry("Duolingo Super", 24_000L, BillingCycle.MONTHLY, 5L, 10, true, false, "Essai gratuit 14 jours langues"),

            // --- Jeux (6L) ---
            new Entry("PlayStation Plus Extra", 38_000L, BillingCycle.MONTHLY, 6L, 15, false, false, "Recharge carte PSN boutique Tunis")
    };

    private DebugDataGenerator() {
    }

    @NonNull
    public static List<Subscription> generate15Subscriptions(@NonNull LocalDate today) {
        List<Subscription> list = new ArrayList<>(TEMPLATES.length);
        Instant now = Instant.now();
        Clock clock = Clock.fixed(
                today.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault()
        );
        BillingCalculator calculator = new BillingCalculator(clock);

        for (Entry entry : TEMPLATES) {
            LocalDate anchorTarget = today.plusDays(entry.daysOffset);
            LocalDate startDate;
            LocalDate trialEndDate = null;

            if (entry.isTrial) {
                startDate = today.minusDays(7);
                trialEndDate = anchorTarget;
            } else {
                startDate = switch (entry.cycle) {
                    case WEEKLY -> anchorTarget.minusWeeks(4);
                    case MONTHLY -> anchorTarget.minusMonths(2);
                    case QUARTERLY -> anchorTarget.minusMonths(3);
                    case YEARLY -> anchorTarget.minusYears(1);
                };
            }

            LocalDate nextDueDate = entry.isTrial
                    ? calculator.nextDueDateWithTrial(trialEndDate, entry.cycle)
                    : calculator.nextDueDate(startDate, entry.cycle);

            SubscriptionStatus status = entry.archived
                    ? SubscriptionStatus.ARCHIVED
                    : SubscriptionStatus.ACTIVE;

            list.add(new Subscription(
                    entry.name,
                    entry.amountMinor,
                    "TND",
                    entry.cycle,
                    startDate,
                    nextDueDate,
                    entry.categoryId,
                    entry.isTrial,
                    trialEndDate,
                    status,
                    null,
                    entry.notes,
                    now,
                    now
            ));
        }

        return list;
    }
}
