package com.example.subwatch.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.AmountFormatter;
import com.example.subwatch.domain.CostCalculator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * ViewModel for the Dashboard screen showing a single cost block for the default currency,
 * trial strip, and upcoming subscriptions (F13, F14, D1).
 */
public class DashboardViewModel extends AndroidViewModel {

    private final SubWatchPreferences preferences;
    private final CostCalculator costCalculator;
    private final Clock clock;
    private final String defaultTrialEndToday;
    private final String defaultTrialEndTomorrow;
    private final String trialEndInDaysFormat;
    private final String trialAdditionalFormat;

    private final MutableLiveData<String> currencyFilter = new MutableLiveData<>();
    private final MediatorLiveData<DashboardUiState> uiState = new MediatorLiveData<>();
    private List<SubscriptionWithCategory> latestActive;
    private List<SubscriptionWithCategory> latestUpcoming;

    public DashboardViewModel(@NonNull Application application) {
        this(application,
                SubscriptionRepository.getInstance(application),
                new SubWatchPreferences(application),
                Clock.systemDefaultZone(),
                application.getString(R.string.dashboard_trial_end_today),
                application.getString(R.string.dashboard_trial_end_tomorrow),
                application.getString(R.string.dashboard_trial_end_in_days),
                application.getString(R.string.dashboard_trial_additional));
    }

    @VisibleForTesting
    public DashboardViewModel(@NonNull Application application,
                              @NonNull SubscriptionRepository repository,
                              @NonNull SubWatchPreferences preferences,
                              @NonNull Clock clock) {
        this(application, repository, preferences, clock,
                "Fin aujourd'hui", "Fin demain", "Fin dans %d jours",
                "+ %1$s / mois après l'essai (%2$s)");
    }

    private DashboardViewModel(@NonNull Application application,
                               @NonNull SubscriptionRepository repository,
                               @NonNull SubWatchPreferences preferences,
                               @NonNull Clock clock,
                               @NonNull String trialEndToday,
                               @NonNull String trialEndTomorrow,
                               @NonNull String trialEndInDaysFormat,
                               @NonNull String trialAdditionalFormat) {
        super(application);
        this.preferences = preferences;
        this.clock = clock;
        this.costCalculator = new CostCalculator();
        this.defaultTrialEndToday = trialEndToday;
        this.defaultTrialEndTomorrow = trialEndTomorrow;
        this.trialEndInDaysFormat = trialEndInDaysFormat;
        this.trialAdditionalFormat = trialAdditionalFormat;
        this.currencyFilter.setValue(preferences.getDefaultCurrency());

        LiveData<List<SubscriptionWithCategory>> activeSubsLiveData =
                repository.getActiveSubscriptionsWithCategorySortedByDueDate();
        LiveData<List<SubscriptionWithCategory>> upcomingSubsLiveData =
                repository.getUpcomingSubscriptionsWithCategory(5);

        uiState.addSource(activeSubsLiveData, activeSubs -> {
            latestActive = activeSubs;
            combineState();
        });
        uiState.addSource(upcomingSubsLiveData, upcomingSubs -> {
            latestUpcoming = upcomingSubs;
            combineState();
        });
        uiState.addSource(currencyFilter, curr -> combineState());
    }

    public LiveData<DashboardUiState> getUiState() {
        return uiState;
    }

    public Clock getClock() {
        return clock;
    }

    /**
     * Re-reads default currency from preferences and updates Dashboard if it changed in Paramètres.
     */
    public void refreshCurrency() {
        String current = preferences.getDefaultCurrency();
        if (!Objects.equals(currencyFilter.getValue(), current)) {
            currencyFilter.setValue(current);
        }
    }

    private void combineState() {
        List<SubscriptionWithCategory> allActive = latestActive != null ? latestActive : Collections.emptyList();
        List<SubscriptionWithCategory> upcoming = latestUpcoming != null ? latestUpcoming : Collections.emptyList();

        if (allActive.isEmpty()) {
            uiState.setValue(new DashboardUiState(
                    true,
                    Collections.emptyList(),
                    0,
                    null,
                    Collections.emptyList()
            ));
            return;
        }

        String selectedCurrency = currencyFilter.getValue();
        if (selectedCurrency == null || selectedCurrency.trim().isEmpty()) {
            selectedCurrency = SubWatchPreferences.DEFAULT_CURRENCY;
        }

        List<Subscription> regularSubs = new ArrayList<>();
        List<Subscription> trialSubsForCurrency = new ArrayList<>();
        int activeTrialCount = 0;
        LocalDate earliestTrialEndDate = null;

        for (SubscriptionWithCategory item : allActive) {
            Subscription sub = item.getSubscription();
            boolean matchesCurrency = selectedCurrency.equalsIgnoreCase(sub.getCurrency());
            if (sub.isTrial()) {
                activeTrialCount++;
                if (matchesCurrency) {
                    trialSubsForCurrency.add(sub);
                }
                LocalDate trialEnd = sub.getTrialEndDate() != null ? sub.getTrialEndDate() : sub.getNextDueDate();
                if (earliestTrialEndDate == null || trialEnd.isBefore(earliestTrialEndDate)) {
                    earliestTrialEndDate = trialEnd;
                }
            } else if (matchesCurrency) {
                regularSubs.add(sub);
            }
        }

        int digits = AmountFormatter.getFractionDigits(selectedCurrency);

        // Compute regular totals (D1: trials excluded from totals)
        List<CostCalculator.Subscription> calcSubs = new ArrayList<>();
        for (Subscription sub : regularSubs) {
            calcSubs.add(new CostCalculator.Subscription(
                    selectedCurrency,
                    sub.getAmountMinor(),
                    sub.getBillingCycle(),
                    false,
                    digits
            ));
        }

        BigDecimal monthlyVal = BigDecimal.ZERO;
        BigDecimal annualVal = BigDecimal.ZERO;

        if (!calcSubs.isEmpty()) {
            Map<String, CostCalculator.Totals> totalsMap = costCalculator.calculateTotals(calcSubs);
            CostCalculator.Totals totals = totalsMap.get(selectedCurrency);
            if (totals != null) {
                monthlyVal = totals.getMonthly();
                annualVal = totals.getAnnual();
            }
        }

        String monthlyFormatted = AmountFormatter.formatForDisplay(monthlyVal, selectedCurrency);
        String annualFormatted = AmountFormatter.formatForDisplay(annualVal, selectedCurrency);

        String trialNote = null;
        if (!trialSubsForCurrency.isEmpty()) {
            BigDecimal trialMonthlySum = BigDecimal.ZERO;
            LocalDate earliestTrialEndForCurrency = null;
            for (Subscription ts : trialSubsForCurrency) {
                BigDecimal m = costCalculator.monthlyEquivalent(ts.getAmountMinor(), ts.getBillingCycle(), digits);
                trialMonthlySum = trialMonthlySum.add(m);
                LocalDate end = ts.getTrialEndDate() != null ? ts.getTrialEndDate() : ts.getNextDueDate();
                if (earliestTrialEndForCurrency == null || end.isBefore(earliestTrialEndForCurrency)) {
                    earliestTrialEndForCurrency = end;
                }
            }
            String trialMonthlyFormatted = AmountFormatter.formatForDisplay(trialMonthlySum, selectedCurrency);
            String trialDateFormatted = "";
            if (earliestTrialEndForCurrency != null) {
                String monthStr = earliestTrialEndForCurrency.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRANCE);
                trialDateFormatted = earliestTrialEndForCurrency.getDayOfMonth() + " " + monthStr;
            }
            trialNote = String.format(Locale.FRANCE, trialAdditionalFormat, trialMonthlyFormatted, trialDateFormatted);
        }

        List<CurrencySummary> summaries = Collections.singletonList(
                new CurrencySummary(selectedCurrency, monthlyFormatted, annualFormatted, trialNote)
        );

        // Trial strip relative end text
        String nextTrialRemainingText = null;
        if (earliestTrialEndDate != null) {
            LocalDate today = LocalDate.now(clock);
            long days = ChronoUnit.DAYS.between(today, earliestTrialEndDate);
            if (days <= 0) {
                nextTrialRemainingText = defaultTrialEndToday;
            } else if (days == 1) {
                nextTrialRemainingText = defaultTrialEndTomorrow;
            } else {
                nextTrialRemainingText = String.format(Locale.FRANCE, trialEndInDaysFormat, (int) days);
            }
        }

        uiState.setValue(new DashboardUiState(
                false,
                summaries,
                activeTrialCount,
                nextTrialRemainingText,
                upcoming
        ));
    }

    /**
     * UI model for a single currency's cost block.
     */
    public static class CurrencySummary {
        private final String currencyCode;
        private final String monthlyAmountFormatted;
        private final String annualAmountFormatted;
        @Nullable private final String trialNote;

        public CurrencySummary(String currencyCode,
                               String monthlyAmountFormatted,
                               String annualAmountFormatted,
                               @Nullable String trialNote) {
            this.currencyCode = currencyCode;
            this.monthlyAmountFormatted = monthlyAmountFormatted;
            this.annualAmountFormatted = annualAmountFormatted;
            this.trialNote = trialNote;
        }

        public String getCurrencyCode() {
            return currencyCode;
        }

        public String getMonthlyAmountFormatted() {
            return monthlyAmountFormatted;
        }

        public String getAnnualAmountFormatted() {
            return annualAmountFormatted;
        }

        @Nullable
        public String getTrialNote() {
            return trialNote;
        }
    }

    /**
     * Complete UI state for Dashboard screen.
     */
    public static class DashboardUiState {
        private final boolean isEmpty;
        private final List<CurrencySummary> currencySummaries;
        private final int activeTrialCount;
        @Nullable private final String nextTrialRemainingText;
        private final List<SubscriptionWithCategory> upcomingSubscriptions;

        public DashboardUiState(boolean isEmpty,
                                List<CurrencySummary> currencySummaries,
                                int activeTrialCount,
                                @Nullable String nextTrialRemainingText,
                                List<SubscriptionWithCategory> upcomingSubscriptions) {
            this.isEmpty = isEmpty;
            this.currencySummaries = currencySummaries;
            this.activeTrialCount = activeTrialCount;
            this.nextTrialRemainingText = nextTrialRemainingText;
            this.upcomingSubscriptions = upcomingSubscriptions;
        }

        public boolean isEmpty() {
            return isEmpty;
        }

        public List<CurrencySummary> getCurrencySummaries() {
            return currencySummaries;
        }

        public int getActiveTrialCount() {
            return activeTrialCount;
        }

        @Nullable
        public String getNextTrialRemainingText() {
            return nextTrialRemainingText;
        }

        public List<SubscriptionWithCategory> getUpcomingSubscriptions() {
            return upcomingSubscriptions;
        }
    }
}
