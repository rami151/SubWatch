package com.example.subwatch.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * ViewModel for the Dashboard screen (F13, F14, D1).
 */
public class DashboardViewModel extends AndroidViewModel {

    private final SubscriptionRepository repository;
    private final CostCalculator costCalculator;
    private final Clock clock;

    private final MediatorLiveData<DashboardUiState> uiState = new MediatorLiveData<>();

    public DashboardViewModel(@NonNull Application application) {
        this(application, SubscriptionRepository.getInstance(application), Clock.systemDefaultZone());
    }

    public DashboardViewModel(@NonNull Application application,
                              @NonNull SubscriptionRepository repository,
                              @NonNull Clock clock) {
        super(application);
        this.repository = repository;
        this.clock = clock;
        this.costCalculator = new CostCalculator();

        LiveData<List<SubscriptionWithCategory>> activeSubsLiveData =
                repository.getActiveSubscriptionsWithCategorySortedByDueDate();
        LiveData<List<SubscriptionWithCategory>> upcomingSubsLiveData =
                repository.getUpcomingSubscriptionsWithCategory(5);

        uiState.addSource(activeSubsLiveData, activeSubs ->
                combineState(activeSubs, upcomingSubsLiveData.getValue()));
        uiState.addSource(upcomingSubsLiveData, upcomingSubs ->
                combineState(activeSubsLiveData.getValue(), upcomingSubs));
    }

    public LiveData<DashboardUiState> getUiState() {
        return uiState;
    }

    public Clock getClock() {
        return clock;
    }

    private void combineState(List<SubscriptionWithCategory> allActive,
                              List<SubscriptionWithCategory> upcoming) {
        if (allActive == null) {
            allActive = Collections.emptyList();
        }
        if (upcoming == null) {
            upcoming = Collections.emptyList();
        }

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

        // Group by currency
        Map<String, List<Subscription>> regularByCurrency = new LinkedHashMap<>();
        Map<String, List<Subscription>> trialsByCurrency = new LinkedHashMap<>();
        int activeTrialCount = 0;
        LocalDate earliestTrialEndDate = null;

        for (SubscriptionWithCategory item : allActive) {
            Subscription sub = item.getSubscription();
            if (sub.isTrial()) {
                activeTrialCount++;
                trialsByCurrency.computeIfAbsent(sub.getCurrency(), k -> new ArrayList<>()).add(sub);
                LocalDate trialEnd = sub.getTrialEndDate() != null ? sub.getTrialEndDate() : sub.getNextDueDate();
                if (earliestTrialEndDate == null || trialEnd.isBefore(earliestTrialEndDate)) {
                    earliestTrialEndDate = trialEnd;
                }
            } else {
                regularByCurrency.computeIfAbsent(sub.getCurrency(), k -> new ArrayList<>()).add(sub);
            }
        }

        // Compute CurrencySummaries for each active currency
        List<String> currencies = new ArrayList<>();
        for (String c : regularByCurrency.keySet()) {
            if (!currencies.contains(c)) currencies.add(c);
        }
        for (String c : trialsByCurrency.keySet()) {
            if (!currencies.contains(c)) currencies.add(c);
        }

        List<CurrencySummary> summaries = new ArrayList<>();
        Application context = getApplication();

        for (String currency : currencies) {
            List<Subscription> regularSubs = regularByCurrency.getOrDefault(currency, Collections.emptyList());
            List<Subscription> trialSubs = trialsByCurrency.getOrDefault(currency, Collections.emptyList());

            int digits = AmountFormatter.getFractionDigits(currency);

            // Compute regular totals (D1: trials excluded from totals)
            List<CostCalculator.Subscription> calcSubs = new ArrayList<>();
            for (Subscription sub : regularSubs) {
                calcSubs.add(new CostCalculator.Subscription(
                        sub.getCurrency(),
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
                CostCalculator.Totals totals = totalsMap.get(currency);
                if (totals != null) {
                    monthlyVal = totals.getMonthly();
                    annualVal = totals.getAnnual();
                }
            }

            String monthlyFormatted = AmountFormatter.formatForDisplay(monthlyVal, currency);
            String annualFormatted = AmountFormatter.formatForDisplay(annualVal, currency);

            // Trial note if trials exist in this currency (D1, Figma 5:33)
            String trialNote = null;
            if (!trialSubs.isEmpty()) {
                BigDecimal trialMonthlySum = BigDecimal.ZERO;
                LocalDate earliestTrialEndForCurrency = null;
                for (Subscription ts : trialSubs) {
                    BigDecimal m = costCalculator.monthlyEquivalent(ts.getAmountMinor(), ts.getBillingCycle(), digits);
                    trialMonthlySum = trialMonthlySum.add(m);
                    LocalDate end = ts.getTrialEndDate() != null ? ts.getTrialEndDate() : ts.getNextDueDate();
                    if (earliestTrialEndForCurrency == null || end.isBefore(earliestTrialEndForCurrency)) {
                        earliestTrialEndForCurrency = end;
                    }
                }
                String trialMonthlyFormatted = AmountFormatter.formatForDisplay(trialMonthlySum, currency);
                String trialDateFormatted = "";
                if (earliestTrialEndForCurrency != null) {
                    String monthStr = earliestTrialEndForCurrency.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRANCE);
                    trialDateFormatted = earliestTrialEndForCurrency.getDayOfMonth() + " " + monthStr;
                }
                trialNote = context.getString(
                        R.string.dashboard_trial_additional,
                        trialMonthlyFormatted,
                        trialDateFormatted
                );
            }

            summaries.add(new CurrencySummary(
                    currency,
                    monthlyFormatted,
                    annualFormatted,
                    trialNote
            ));
        }

        // Trial strip relative end text
        String nextTrialRemainingText = null;
        if (earliestTrialEndDate != null) {
            LocalDate today = LocalDate.now(clock);
            long days = ChronoUnit.DAYS.between(today, earliestTrialEndDate);
            if (days <= 0) {
                nextTrialRemainingText = context.getString(R.string.dashboard_trial_end_today);
            } else if (days == 1) {
                nextTrialRemainingText = context.getString(R.string.dashboard_trial_end_tomorrow);
            } else {
                nextTrialRemainingText = context.getString(R.string.dashboard_trial_end_in_days, (int) days);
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
