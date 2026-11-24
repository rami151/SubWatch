package com.example.subwatch.domain;

import com.example.subwatch.data.entity.Subscription;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Pure-Java reminder selector for SubWatch (D6).
 * <p>
 * Evaluates active subscriptions against the configured reminder delay N (F9),
 * ensuring reminders are only sent within the reminder window and only once per
 * due date occurrence (RG7). Archived subscriptions are excluded (RG5).
 */
public class ReminderSelector {

    private final Clock clock;

    public ReminderSelector() {
        this(Clock.systemDefaultZone());
    }

    public ReminderSelector(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    /**
     * Represents a subscription selected for reminder notification.
     */
    public static final class ReminderCandidate {
        private final Subscription subscription;
        private final LocalDate dueDate;
        private final boolean isTrial;

        public ReminderCandidate(Subscription subscription, LocalDate dueDate, boolean isTrial) {
            this.subscription = Objects.requireNonNull(subscription, "subscription must not be null");
            this.dueDate = Objects.requireNonNull(dueDate, "dueDate must not be null");
            this.isTrial = isTrial;
        }

        public Subscription getSubscription() {
            return subscription;
        }

        public LocalDate getDueDate() {
            return dueDate;
        }

        public boolean isTrial() {
            return isTrial;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            ReminderCandidate that = (ReminderCandidate) o;
            return isTrial == that.isTrial &&
                    subscription.getId() == that.subscription.getId() &&
                    dueDate.equals(that.dueDate);
        }

        @Override
        public int hashCode() {
            return Objects.hash(subscription.getId(), dueDate, isTrial);
        }

        @Override
        public String toString() {
            return "ReminderCandidate{" +
                    "subscriptionId=" + subscription.getId() +
                    ", name='" + subscription.getName() + '\'' +
                    ", dueDate=" + dueDate +
                    ", isTrial=" + isTrial +
                    '}';
        }
    }

    /**
     * Selects active subscriptions whose next due date falls within the reminder window
     * [today, today + delayDays] and that have not yet been notified for that due date.
     *
     * @param subscriptions list of all candidate subscriptions
     * @param delayDays     number of days before due date to notify (0 to 14)
     * @return list of ReminderCandidates to notify
     */
    public List<ReminderCandidate> selectReminders(List<Subscription> subscriptions, int delayDays) {
        if (subscriptions == null || subscriptions.isEmpty() || delayDays < 0) {
            return Collections.emptyList();
        }

        LocalDate today = LocalDate.now(clock);
        LocalDate threshold = today.plusDays(delayDays);
        List<ReminderCandidate> candidates = new ArrayList<>();

        for (Subscription sub : subscriptions) {
            // RG5: archived excluded
            if (sub.getStatus() != SubscriptionStatus.ACTIVE) {
                continue;
            }

            LocalDate dueDate = sub.getNextDueDate();
            if (dueDate == null) {
                continue;
            }

            // F9, RG1: due date must be in [today, today + delayDays]
            if (dueDate.isBefore(today) || dueDate.isAfter(threshold)) {
                continue;
            }

            // RG7: only notify once per occurrence (last_notified_due != next_due_date)
            if (dueDate.equals(sub.getLastNotifiedDue())) {
                continue;
            }

            candidates.add(new ReminderCandidate(sub, dueDate, sub.isTrial()));
        }

        return candidates;
    }
}
