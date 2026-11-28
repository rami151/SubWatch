package com.example.subwatch.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.StatsCalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * ViewModel for the Statistiques tab (F15, RG9, D1, D2).
 */
public class StatsViewModel extends AndroidViewModel {

    private final SubscriptionRepository repository;
    private final SubWatchPreferences preferences;
    private final LiveData<StatsCalculator.Result> statsResult;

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
        this.repository = repository;
        this.preferences = preferences;

        int defaultCategoryColor = 0xFF5C675F;
        StatsCalculator calculator = new StatsCalculator();

        this.statsResult = Transformations.map(repository.getActiveSubscriptionsWithCategorySortedByCost(), list -> {
            String defaultCurrency = preferences.getDefaultCurrency();
            List<StatsCalculator.InputItem> inputItems = new ArrayList<>();
            if (list != null) {
                for (SubscriptionWithCategory item : list) {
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
            return calculator.calculate(inputItems, defaultCurrency, uncategorizedLabel, defaultCategoryColor);
        });
    }

    public LiveData<StatsCalculator.Result> getStatsResult() {
        return statsResult;
    }

    public String getDefaultCurrency() {
        return preferences.getDefaultCurrency();
    }
}
