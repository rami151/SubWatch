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
 * Generates 50 realistic mock subscriptions tailored to the Tunisian market
 * (rent, local ISPs/telecoms, utilities, transport, regional & international SaaS)
 * for debug testing.
 */
public final class DebugDataGenerator {

    private static final class Entry {
        final String name;
        final long amountMinor;
        final String currency;
        final BillingCycle cycle;
        final long categoryId;
        final int daysOffset;
        final boolean isTrial;
        final boolean archived;
        @Nullable final String notes;

        Entry(String name, long amountMinor, String currency, BillingCycle cycle,
              long categoryId, int daysOffset, boolean isTrial, boolean archived, @Nullable String notes) {
            this.name = name;
            this.amountMinor = amountMinor;
            this.currency = currency;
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
            // --- Autre (7L): Logement, Télécoms TT/Orange/Ooredoo/Topnet, Factures, Transport ---
            new Entry("Loyer Appartement", 950_000L, "TND", BillingCycle.MONTHLY, 7L, 0, false, false, "Appartement S+2, virement fin de mois"),
            new Entry("Fibre Optique Tunisie Télécom", 89_900L, "TND", BillingCycle.MONTHLY, 7L, 1, false, false, "Offre Waffi Fibre 50 Mbps"),
            new Entry("Box 4G/5G Orange Tunisie", 65_000L, "TND", BillingCycle.MONTHLY, 7L, 2, false, false, "Darbox Orange illimité maison"),
            new Entry("Box Internet Ooredoo", 59_900L, "TND", BillingCycle.MONTHLY, 7L, 3, false, false, "Superbox Fixe 4G"),
            new Entry("Abonnement Topnet VDSL", 54_500L, "TND", BillingCycle.MONTHLY, 7L, 5, false, false, "Ligne fixe et VDSL 20 Mbps"),
            new Entry("Abonnement GlobalNet ADSL", 42_000L, "TND", BillingCycle.MONTHLY, 7L, 7, false, true, "Ancienne ligne ADSL résiliée"),
            new Entry("Forfait Mobile Tunisie Télécom", 25_000L, "TND", BillingCycle.MONTHLY, 7L, 9, false, false, "Forfait TT 25 Go et appels nationaux"),
            new Entry("Forfait Orange Oh! 35", 35_000L, "TND", BillingCycle.MONTHLY, 7L, 11, false, false, "Orange Tunisie 40 Go et appels illimités"),
            new Entry("Forfait Ooredoo Do! Max", 30_000L, "TND", BillingCycle.MONTHLY, 7L, 13, false, false, "Ooredoo 30 Go et appels tous opérateurs"),
            new Entry("Facture Électricité STEG", 145_000L, "TND", BillingCycle.QUARTERLY, 7L, 15, false, false, "Estimation trimestrielle compteur STEG"),
            new Entry("Facture Eau SONEDE", 48_500L, "TND", BillingCycle.QUARTERLY, 7L, 18, false, false, "Relevé trimestriel eau potable"),
            new Entry("Syndic Résidence", 70_000L, "TND", BillingCycle.MONTHLY, 7L, 20, false, false, "Frais de copropriété et gardiennage"),
            new Entry("California Gym Tunisie", 165_000L, "TND", BillingCycle.MONTHLY, 7L, 22, false, false, "Abonnement mensuel accès tous clubs"),
            new Entry("Assurance Auto STAR", 720_000L, "TND", BillingCycle.YEARLY, 7L, 25, false, false, "Échéance annuelle tiers et bris de glace"),
            new Entry("Télépéage Autoroute A1", 40_000L, "TND", BillingCycle.MONTHLY, 7L, 4, false, false, "Recharge badge Tunisie Autoroutes"),
            new Entry("Parking Centre-Ville", 80_000L, "TND", BillingCycle.MONTHLY, 7L, 6, false, false, "Place réservée avenue Habib Bourguiba"),
            new Entry("Carte Abonnement TRANSTU", 28_000L, "TND", BillingCycle.MONTHLY, 7L, 8, false, false, "Métro léger et bus Grand Tunis"),
            new Entry("Frais Bancaires BIAT", 22_000L, "TND", BillingCycle.QUARTERLY, 7L, 10, false, false, "Pack compte courant et carte bancaire"),

            // --- Vidéo (1L) ---
            new Entry("Shahid VIP", 14_900L, "TND", BillingCycle.MONTHLY, 1L, 2, true, false, "Essai Pack Sport et Divertissement"),
            new Entry("Netflix Tunisie", 32_000L, "TND", BillingCycle.MONTHLY, 1L, 12, false, false, "Forfait Standard"),
            new Entry("Watch iT", 12_000L, "TND", BillingCycle.MONTHLY, 1L, 14, false, false, "Séries et chaînes arabes en streaming"),
            new Entry("beIN Connect Tunisie", 39_000L, "TND", BillingCycle.MONTHLY, 1L, 16, false, false, "Matchs Ligue des Champions et championnats"),
            new Entry("YouTube Premium", 19_500L, "TND", BillingCycle.MONTHLY, 1L, 17, false, false, "Lecture sans publicité et YouTube Music"),
            new Entry("Disney+", 29_000L, "TND", BillingCycle.MONTHLY, 1L, 19, false, false, "Catalogue Marvel, Pixar et Star Wars"),
            new Entry("Amazon Prime Video", 15_000L, "TND", BillingCycle.MONTHLY, 1L, 21, false, true, "Résilié après la fin de saison"),

            // --- Musique (2L) ---
            new Entry("Spotify Tunisie", 14_500L, "TND", BillingCycle.MONTHLY, 2L, 23, false, false, "Compte individuel facturé via opérateur"),
            new Entry("Anghami Plus", 11_900L, "TND", BillingCycle.MONTHLY, 2L, 24, false, false, "Paiement mensuel sur solde Tunisie Télécom"),
            new Entry("Apple Music", 15_900L, "TND", BillingCycle.MONTHLY, 2L, 26, false, false, "Audio spatial Lossless"),
            new Entry("Deezer Premium", 22_000L, "TND", BillingCycle.MONTHLY, 2L, 27, false, true, "Ancien compte remplacé par Spotify"),
            new Entry("YallaPlay Musique", 4_500L, "TND", BillingCycle.WEEKLY, 2L, 3, false, false, "Pass musical hebdomadaire mobile"),

            // --- Cloud (3L) ---
            new Entry("iCloud+ 200 Go", 10_500L, "TND", BillingCycle.MONTHLY, 3L, 1, false, false, "Sauvegarde iPhone et photothèque"),
            new Entry("Google One 100 Go", 6_500L, "TND", BillingCycle.MONTHLY, 3L, 5, false, false, "Stockage Google Drive et Gmail"),
            new Entry("Microsoft OneDrive", 32_000L, "TND", BillingCycle.YEARLY, 3L, 28, false, false, "Archivage annuel documents personnels"),
            new Entry("Dropbox Plus", 38_000L, "TND", BillingCycle.MONTHLY, 3L, 11, false, true, "Ancien espace de partage fichiers"),
            new Entry("Nom de domaine .tn", 45_000L, "TND", BillingCycle.YEARLY, 3L, 29, false, false, "Renouvellement annuel auprès de l'ATI"),
            new Entry("Hébergement OVH Cloud", 20_000L, "TND", BillingCycle.MONTHLY, 3L, 15, false, false, "Serveur VPS projets web"),

            // --- Logiciels (4L) ---
            new Entry("ChatGPT Plus", 65_000L, "TND", BillingCycle.MONTHLY, 4L, 2, false, false, "Assistant IA personnel"),
            new Entry("Microsoft 365 Personnel", 24_000L, "TND", BillingCycle.MONTHLY, 4L, 7, false, false, "Suite Word, Excel et PowerPoint"),
            new Entry("Canva Pro", 36_000L, "TND", BillingCycle.MONTHLY, 4L, 13, false, false, "Créations graphiques et réseaux sociaux"),
            new Entry("GitHub Copilot", 32_000L, "TND", BillingCycle.MONTHLY, 4L, 18, false, false, "Assistant de programmation IA"),
            new Entry("Adobe Creative Cloud", 185_000L, "TND", BillingCycle.MONTHLY, 4L, 22, false, true, "Licence résiliée après le PFE"),
            new Entry("Antivirus Kaspersky", 65_000L, "TND", BillingCycle.YEARLY, 4L, 26, false, false, "Licence annuelle protection 1 PC"),

            // --- Éducation (5L) ---
            new Entry("GoMyCode Parcours", 320_000L, "TND", BillingCycle.MONTHLY, 5L, 4, false, false, "Échéance mensuelle formation développement"),
            new Entry("Coursera Plus", 120_000L, "TND", BillingCycle.MONTHLY, 5L, 5, true, false, "Essai gratuit certification professionnelle"),
            new Entry("Duolingo Super", 24_000L, "TND", BillingCycle.MONTHLY, 5L, 8, true, false, "Essai gratuit 14 jours langues"),
            new Entry("TakiAcademy Soutien", 75_000L, "TND", BillingCycle.MONTHLY, 5L, 14, false, true, "Soutien scolaire en ligne"),

            // --- Jeux (6L) ---
            new Entry("PlayStation Plus Extra", 38_000L, "TND", BillingCycle.MONTHLY, 6L, 6, false, false, "Recharge carte PSN boutique Tunis"),
            new Entry("Xbox Game Pass", 48_000L, "TND", BillingCycle.MONTHLY, 6L, 9, false, false, "Catalogue jeux PC et console"),
            new Entry("Discord Nitro", 32_000L, "TND", BillingCycle.MONTHLY, 6L, 20, false, false, "Boost serveur et partage HD"),
            new Entry("Orange Gaming Club", 5_000L, "TND", BillingCycle.WEEKLY, 6L, 1, false, false, "Pass jeux hebdomadaire mobile Orange")
    };

    private DebugDataGenerator() {
    }

    @NonNull
    public static List<Subscription> generate50Subscriptions(@NonNull LocalDate today) {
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
                    entry.currency,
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
