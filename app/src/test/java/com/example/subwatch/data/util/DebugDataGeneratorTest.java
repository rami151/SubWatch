package com.example.subwatch.data.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.domain.SubscriptionStatus;

import org.junit.Test;

import java.time.LocalDate;
import java.util.List;

public class DebugDataGeneratorTest {

    @Test
    public void generate200Subscriptions_createsExactly200ValidSubscriptions() {
        LocalDate today = LocalDate.of(2026, 11, 28);
        List<Subscription> subs = DebugDataGenerator.generate200Subscriptions(today);

        assertEquals(200, subs.size());

        int activeCount = 0;
        int archivedCount = 0;
        int trialCount = 0;
        int eurCount = 0;
        int usdCount = 0;
        int gbpCount = 0;

        for (Subscription sub : subs) {
            assertNotNull(sub.getName());
            assertTrue(sub.getName().length() > 0 && sub.getName().length() <= 50);
            assertTrue(sub.getAmountMinor() > 0);
            assertNotNull(sub.getCurrency());
            assertNotNull(sub.getBillingCycle());
            assertNotNull(sub.getStartDate());
            assertNotNull(sub.getNextDueDate());
            assertNotNull(sub.getCategoryId());

            if (sub.getStatus() == SubscriptionStatus.ACTIVE) {
                activeCount++;
            } else if (sub.getStatus() == SubscriptionStatus.ARCHIVED) {
                archivedCount++;
            }

            if (sub.isTrial()) {
                trialCount++;
                assertNotNull(sub.getTrialEndDate());
                assertTrue(sub.getTrialEndDate().isAfter(today));
            }

            if ("EUR".equals(sub.getCurrency())) {
                eurCount++;
            } else if ("USD".equals(sub.getCurrency())) {
                usdCount++;
            } else if ("GBP".equals(sub.getCurrency())) {
                gbpCount++;
            }
        }

        assertEquals(180, activeCount);
        assertEquals(20, archivedCount);
        assertEquals(5, trialCount);
        assertEquals(170, eurCount);
        assertEquals(20, usdCount);
        assertEquals(10, gbpCount);
    }
}
