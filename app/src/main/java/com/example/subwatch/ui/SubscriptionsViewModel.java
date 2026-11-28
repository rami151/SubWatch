package com.example.subwatch.ui;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.SubscriptionStatus;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * ViewModel for the Abonnements list screen (F5, F6).
 * Handles sorting, status filtering (active / archived), category filtering, and search.
 */
public class SubscriptionsViewModel extends AndroidViewModel {

    public enum SortMode {
        DUE_DATE,
        NAME,
        COST
    }

    private static class QueryParams {
        final SubscriptionStatus status;
        final SortMode sortMode;

        QueryParams(@NonNull SubscriptionStatus status, @NonNull SortMode sortMode) {
            this.status = status;
            this.sortMode = sortMode;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            QueryParams that = (QueryParams) o;
            return status == that.status && sortMode == that.sortMode;
        }

        @Override
        public int hashCode() {
            return Objects.hash(status, sortMode);
        }
    }

    private final SubscriptionRepository repository;
    private final Clock clock;

    private final MutableLiveData<SortMode> sortMode = new MutableLiveData<>(SortMode.DUE_DATE);
    private final MutableLiveData<SubscriptionStatus> statusFilter = new MutableLiveData<>(SubscriptionStatus.ACTIVE);
    private final MutableLiveData<Long> categoryFilter = new MutableLiveData<>(null);
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");

    private final LiveData<Integer> activeCount;
    private final LiveData<Integer> archivedCount;
    private final LiveData<List<Category>> allCategories;
    private final MediatorLiveData<List<SubscriptionWithCategory>> filteredSubscriptions = new MediatorLiveData<>();

    public SubscriptionsViewModel(@NonNull Application application) {
        this(application, SubscriptionRepository.getInstance(application), Clock.systemDefaultZone());
    }

    @VisibleForTesting
    public SubscriptionsViewModel(@NonNull Application application,
                                  @NonNull SubscriptionRepository repository,
                                  @NonNull Clock clock) {
        super(application);
        this.repository = repository;
        this.clock = clock;
        this.activeCount = repository.getActiveCount();
        this.archivedCount = repository.getArchivedCount();
        this.allCategories = repository.getAllCategories();

        MediatorLiveData<QueryParams> queryParams = new MediatorLiveData<>();
        queryParams.addSource(statusFilter, status -> {
            SortMode mode = sortMode.getValue() != null ? sortMode.getValue() : SortMode.DUE_DATE;
            queryParams.setValue(new QueryParams(status != null ? status : SubscriptionStatus.ACTIVE, mode));
        });
        queryParams.addSource(sortMode, mode -> {
            SubscriptionStatus status = statusFilter.getValue() != null ? statusFilter.getValue() : SubscriptionStatus.ACTIVE;
            queryParams.setValue(new QueryParams(status, mode != null ? mode : SortMode.DUE_DATE));
        });

        LiveData<List<SubscriptionWithCategory>> baseSubscriptions = Transformations.switchMap(queryParams, params -> {
            SubscriptionStatus status = params.status;
            return switch (params.sortMode) {
                case NAME -> repository.getSubscriptionsWithCategoryByStatusSortedByName(status);
                case COST -> repository.getSubscriptionsWithCategoryByStatusSortedByCost(status);
                default -> repository.getSubscriptionsWithCategoryByStatusSortedByDueDate(status);
            };
        });

        filteredSubscriptions.addSource(baseSubscriptions, list -> applyFilters(list, categoryFilter.getValue(), searchQuery.getValue()));
        filteredSubscriptions.addSource(categoryFilter, catId -> applyFilters(baseSubscriptions.getValue(), catId, searchQuery.getValue()));
        filteredSubscriptions.addSource(searchQuery, query -> applyFilters(baseSubscriptions.getValue(), categoryFilter.getValue(), query));
    }

    private void applyFilters(@Nullable List<SubscriptionWithCategory> list,
                              @Nullable Long catId,
                              @Nullable String query) {
        if (list == null) {
            filteredSubscriptions.setValue(Collections.emptyList());
            return;
        }
        String cleanQuery = (query != null) ? query.trim().toLowerCase(Locale.ROOT) : "";
        List<SubscriptionWithCategory> result = new ArrayList<>();
        for (SubscriptionWithCategory item : list) {
            // Category filter
            if (catId != null) {
                Category cat = item.getCategory();
                if (catId == -1L) {
                    if (item.getSubscription().getCategoryId() != null) {
                        continue;
                    }
                } else {
                    if (cat == null || cat.getId() != catId) {
                        continue;
                    }
                }
            }
            // Search query filter
            if (!cleanQuery.isEmpty()) {
                String name = item.getSubscription().getName().toLowerCase(Locale.ROOT);
                if (!name.contains(cleanQuery)) {
                    continue;
                }
            }
            result.add(item);
        }
        filteredSubscriptions.setValue(result);
    }

    public LiveData<SortMode> getSortMode() {
        return sortMode;
    }

    public void setSortMode(@NonNull SortMode mode) {
        if (sortMode.getValue() != mode) {
            sortMode.setValue(mode);
        }
    }

    public LiveData<SubscriptionStatus> getStatusFilter() {
        return statusFilter;
    }

    public void setStatusFilter(@NonNull SubscriptionStatus status) {
        if (statusFilter.getValue() != status) {
            statusFilter.setValue(status);
        }
    }

    public LiveData<Long> getCategoryFilter() {
        return categoryFilter;
    }

    public void setCategoryFilter(@Nullable Long categoryId) {
        if (!Objects.equals(categoryFilter.getValue(), categoryId)) {
            categoryFilter.setValue(categoryId);
        }
    }

    public LiveData<String> getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(@NonNull String query) {
        if (!Objects.equals(searchQuery.getValue(), query)) {
            searchQuery.setValue(query);
        }
    }

    public LiveData<List<SubscriptionWithCategory>> getSubscriptions() {
        return filteredSubscriptions;
    }

    public LiveData<Integer> getActiveCount() {
        return activeCount;
    }

    public LiveData<Integer> getArchivedCount() {
        return archivedCount;
    }

    public LiveData<List<Category>> getAllCategories() {
        return allCategories;
    }

    public Clock getClock() {
        return clock;
    }
}
