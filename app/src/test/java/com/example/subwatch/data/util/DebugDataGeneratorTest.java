package com.example.subwatch.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.domain.BillingCycle;
import com.example.subwatch.domain.SubscriptionStatus;

import org.junit.Test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DebugDataGeneratorTest {

    @Test
    public void generate15Subscriptions_creates15TunisianMarketSubscriptionsInTnd() {
        LocalDate today = LocalDate.of(2026, 12, 4);
        List<Subscription> subs = DebugDataGenerator.generate15Subscriptions(today);

        assertEquals(15, subs.size());

        int activeCount = 0;
        int archivedCount = 0;
        int trialCount = 0;
        Set<Long> categoryIds = new HashSet<>();
        Set<BillingCycle> cycles = new HashSet<>();
        Set<String> names = new HashSet<>();

        for (Subscription sub : subs) {
            assertNotNull(sub.getName());
            assertTrue(sub.getName().length() > 0 && sub.getName().length() <= 50);
            assertTrue(sub.getNotes() == null || sub.getNotes().length() <= 200);
            assertTrue(sub.getAmountMinor() > 0);
            assertEquals("TND", sub.getCurrency());
            assertNotNull(sub.getBillingCycle());
            assertNotNull(sub.getStartDate());
            assertNotNull(sub.getNextDueDate());
            assertFalse(sub.getNextDueDate().isBefore(today));
            assertNotNull(sub.getCategoryId());

            categoryIds.add(sub.getCategoryId());
            cycles.add(sub.getBillingCycle());
            names.add(sub.getName());

            if (sub.getStatus() == SubscriptionStatus.ACTIVE) {
                activeCount++;
            } else if (sub.getStatus() == SubscriptionStatus.ARCHIVED) {
                archivedCount++;
            }

            if (sub.isTrial()) {
                trialCount++;
                assertNotNull(sub.getTrialEndDate());
                assertTrue(sub.getTrialEndDate().isAfter(sub.getStartDate()));
                assertTrue(sub.getTrialEndDate().isAfter(today));
            }
        }

        assertEquals(13, activeCount);
        assertEquals(2, archivedCount);
        assertEquals(2, trialCount);
        assertEquals(7, categoryIds.size());
        assertEquals(4, cycles.size());

        assertTrue(names.contains("Loyer Appartement"));
        assertTrue(names.contains("Fibre Optique Tunisie Télécom"));
        assertTrue(names.contains("Box 4G/5G Orange Tunisie"));
        assertTrue(names.contains("Forfait Ooredoo Do! Max"));
        assertTrue(names.contains("Facture Électricité STEG"));
    }
}
