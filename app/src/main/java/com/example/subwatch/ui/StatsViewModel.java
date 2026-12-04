package com.example.subwatch.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.StatsCalculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * ViewModel for the Statistiques tab (F15, RG9, D1).
 */
public class StatsViewModel extends AndroidViewModel {

    private final SubWatchPreferences preferences;
    private final MutableLiveData<String> currencyFilter = new MutableLiveData<>();
    private final MediatorLiveData<StatsCalculator.Result> statsResult = new MediatorLiveData<>();
    private final StatsCalculator calculator = new StatsCalculator();
    private final String uncategorizedLabel;
    private List<SubscriptionWithCategory> latestActiveList;

    public StatsViewModel(@NonNull Application application) {
        this(application, SubscriptionRepository.getInstance(application), new SubWatchPreferences(application),
                application.getString(R.string.category_uncategorized));
    }

    @VisibleForTesting
    public StatsViewModel(@NonNull Application application,
                          @NonNull SubscriptionRepository repository,
                          @NonNull SubWatchPreferences preferences) {
        this(application, repository, preferences, "Non classé");
    }

    @VisibleForTesting
    public StatsViewModel(@NonNull Application application,
                          @NonNull SubscriptionRepository repository,
                          @NonNull SubWatchPreferences preferences,
                          @NonNull String uncategorizedLabel) {
        super(application);
        this.preferences = preferences;
        this.uncategorizedLabel = uncategorizedLabel;
        this.currencyFilter.setValue(preferences.getDefaultCurrency());

        LiveData<List<SubscriptionWithCategory>> activeSource =
                repository.getActiveSubscriptionsWithCategorySortedByCost();

        statsResult.addSource(activeSource, list -> {
            latestActiveList = list;
            recomputeStats();
        });
        statsResult.addSource(currencyFilter, currency -> recomputeStats());
    }

    public LiveData<StatsCalculator.Result> getStatsResult() {
        return statsResult;
    }

    public String getDefaultCurrency() {
        return preferences.getDefaultCurrency();
    }

    /**
     * Re-checks the preferred default currency and recomputes stats if it changed in Paramètres.
     */
    public void refreshCurrency() {
        String current = preferences.getDefaultCurrency();
        if (!Objects.equals(currencyFilter.getValue(), current)) {
            currencyFilter.setValue(current);
        }
    }

    private void recomputeStats() {
        int defaultCategoryColor = 0xFF5C675F;
        String defaultCurrency = currencyFilter.getValue();
        List<StatsCalculator.InputItem> inputItems = new ArrayList<>();
        if (latestActiveList != null) {
            for (SubscriptionWithCategory item : latestActiveList) {
                Subscription sub = item.getSubscription();
                Category cat = item.getCategory();
                inputItems.add(new StatsCalculator.InputItem(
                        sub.getName(),
                        sub.getAmountMinor(),
                        sub.getCurrency(),
                        sub.getBillingCycle(),
                        sub.isTrial(),
                        cat != null ? cat.getId() : null,
                        cat != null ? cat.getName() : null,
                        cat != null ? cat.getColor() : defaultCategoryColor
                ));
            }
        }
        statsResult.setValue(calculator.calculate(inputItems, defaultCurrency, uncategorizedLabel, defaultCategoryColor));
    }
}
