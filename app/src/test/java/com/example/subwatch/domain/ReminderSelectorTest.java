package com.example.subwatch.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.subwatch.data.entity.Subscription;

import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Unit tests for ReminderSelector (D6, RG5, RG7, F9, F11).
 */
public class ReminderSelectorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 24);
    private ReminderSelector selector;

    @Before
    public void setUp() {
        Clock fixedClock = Clock.fixed(
                TODAY.atStartOfDay().toInstant(ZoneOffset.UTC),
                ZoneOffset.UTC
        );
        selector = new ReminderSelector(fixedClock);
    }

    private Subscription createSubscription(long id, String name, LocalDate nextDue,
                                           SubscriptionStatus status, boolean isTrial,
                                           LocalDate lastNotifiedDue) {
        return new Subscription.Builder()
                .id(id)
                .name(name)
                .amountMinor(1000L) // 10.00 EUR
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(TODAY.minusMonths(1))
                .nextDueDate(nextDue)
                .status(status)
                .isTrial(isTrial)
                .lastNotifiedDue(lastNotifiedDue)
                .build();
    }

    @Test
    public void selectReminders_dueWithinWindow_isSelected() {
        // Due in 2 days, delay is 3 days -> within window [today, today+3]
        Subscription sub = createSubscription(1L, "Netflix", TODAY.plusDays(2),
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertEquals(1, result.size());
        assertEquals(sub.getId(), result.get(0).getSubscription().getId());
        assertEquals(TODAY.plusDays(2), result.get(0).getDueDate());
        assertFalse(result.get(0).isTrial());
    }

    @Test
    public void selectReminders_dueToday_isSelected() {
        // Due today, delay is 3 days -> within window [today, today+3]
        Subscription sub = createSubscription(1L, "Spotify", TODAY,
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertEquals(1, result.size());
        assertEquals(TODAY, result.get(0).getDueDate());
    }

    @Test
    public void selectReminders_dueExactlyOnThreshold_isSelected() {
        // Due in 3 days, delay is 3 days -> within window [today, today+3]
        Subscription sub = createSubscription(1L, "Gym", TODAY.plusDays(3),
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertEquals(1, result.size());
        assertEquals(TODAY.plusDays(3), result.get(0).getDueDate());
    }

    @Test
    public void selectReminders_dueAfterWindow_isIgnored() {
        // Due in 4 days, delay is 3 days -> strictly after threshold
        Subscription sub = createSubscription(1L, "iCloud", TODAY.plusDays(4),
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertTrue(result.isEmpty());
    }

    @Test
    public void selectReminders_dueInPast_isIgnored() {
        // Due yesterday (unhandled overdue) -> should not notify for passed dates
        Subscription sub = createSubscription(1L, "Overdue Sub", TODAY.minusDays(1),
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertTrue(result.isEmpty());
    }

    @Test
    public void selectReminders_alreadyNotifiedForCurrentDueDate_isIgnored_RG7() {
        // Due in 2 days, but lastNotifiedDue equals nextDueDate -> RG7: only notify once per occurrence
        Subscription sub = createSubscription(1L, "Netflix", TODAY.plusDays(2),
                SubscriptionStatus.ACTIVE, false, TODAY.plusDays(2));

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertTrue("Should not notify twice for the same due date (RG7)", result.isEmpty());
    }

    @Test
    public void selectReminders_notifiedForPreviousCycle_isSelected_RG7() {
        // Due in 2 days, lastNotifiedDue was last month's occurrence -> can notify for new due date!
        Subscription sub = createSubscription(1L, "Netflix", TODAY.plusDays(2),
                SubscriptionStatus.ACTIVE, false, TODAY.minusDays(28));

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertEquals(1, result.size());
        assertEquals(sub.getId(), result.get(0).getSubscription().getId());
    }

    @Test
    public void selectReminders_archivedSubscription_isIgnored_RG5() {
        // Archived subscription due tomorrow -> RG5: excluded from reminders
        Subscription sub = createSubscription(1L, "Old Sub", TODAY.plusDays(1),
                SubscriptionStatus.ARCHIVED, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertTrue("Archived subscriptions must be excluded from reminders (RG5)", result.isEmpty());
    }

    @Test
    public void selectReminders_trialSubscription_hasTrialFlag_F11() {
        // Free trial ending in 2 days -> candidate.isTrial() is true
        Subscription sub = createSubscription(1L, "Duolingo Trial", TODAY.plusDays(2),
                SubscriptionStatus.ACTIVE, true, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), 3);

        assertEquals(1, result.size());
        assertTrue("Trial subscription must have isTrial true (F11)", result.get(0).isTrial());
    }

    @Test
    public void selectReminders_delayZero_onlySelectsDueToday() {
        Subscription dueToday = createSubscription(1L, "Today", TODAY,
                SubscriptionStatus.ACTIVE, false, null);
        Subscription dueTomorrow = createSubscription(2L, "Tomorrow", TODAY.plusDays(1),
                SubscriptionStatus.ACTIVE, false, null);

        List<Subscription> list = new ArrayList<>();
        list.add(dueToday);
        list.add(dueTomorrow);

        List<ReminderSelector.ReminderCandidate> result = selector.selectReminders(list, 0);

        assertEquals(1, result.size());
        assertEquals(dueToday.getId(), result.get(0).getSubscription().getId());
    }

    @Test
    public void selectReminders_negativeDelay_returnsEmpty() {
        Subscription sub = createSubscription(1L, "Sub", TODAY,
                SubscriptionStatus.ACTIVE, false, null);

        List<ReminderSelector.ReminderCandidate> result =
                selector.selectReminders(Collections.singletonList(sub), -1);

        assertTrue(result.isEmpty());
    }

    @Test
    public void selectReminders_emptyOrNullList_returnsEmpty() {
        assertTrue(selector.selectReminders(null, 3).isEmpty());
        assertTrue(selector.selectReminders(Collections.emptyList(), 3).isEmpty());
    }
}
