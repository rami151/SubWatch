package com.example.subwatch.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.arch.core.executor.ArchTaskExecutor;
import androidx.arch.core.executor.TaskExecutor;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.subwatch.data.dao.CategoryDao;
import com.example.subwatch.data.dao.SubscriptionDao;
import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.domain.BillingCycle;
import com.example.subwatch.domain.SubscriptionStatus;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;

public class DashboardViewModelTest {

    private MutableLiveData<List<SubscriptionWithCategory>> activeListLiveData;
    private MutableLiveData<List<SubscriptionWithCategory>> upcomingListLiveData;
    private Clock fixedClock;

    @Before
    public void setUp() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override public void executeOnDiskIO(@NonNull Runnable runnable) { runnable.run(); }
            @Override public void postToMainThread(@NonNull Runnable runnable) { runnable.run(); }
            @Override public boolean isMainThread() { return true; }
        });

        activeListLiveData = new MutableLiveData<>(Collections.emptyList());
        upcomingListLiveData = new MutableLiveData<>(Collections.emptyList());
        fixedClock = Clock.fixed(Instant.parse("2026-12-04T09:00:00Z"), ZoneOffset.UTC);
    }

    @After
    public void tearDown() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void testDashboardShowsSingleCardForDefaultCurrency_andRefreshesOnChange() {
        FakeSubDao fakeSubDao = new FakeSubDao(activeListLiveData, upcomingListLiveData);
        SubscriptionRepository repo = new SubscriptionRepository(fakeSubDao, new FakeCatDao(), new DirectExecutor());

        Category cat = new Category("Autre", 0xFF5C675F);
        Subscription tndSub = new Subscription.Builder()
                .id(1L).name("Loyer Appartement").amountMinor(950_000L).currency("TND")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 12, 4)).status(SubscriptionStatus.ACTIVE).build();
        Subscription eurSub = new Subscription.Builder()
                .id(2L).name("Netflix").amountMinor(1599L).currency("EUR")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 12, 5)).status(SubscriptionStatus.ACTIVE).build();
        List<SubscriptionWithCategory> items = List.of(
                new SubscriptionWithCategory(tndSub, cat),
                new SubscriptionWithCategory(eurSub, cat)
        );
        activeListLiveData.setValue(items);
        upcomingListLiveData.setValue(items);

        final String[] currentCurrency = {"TND"};
        SubWatchPreferences prefs = new SubWatchPreferences() {
            @Override
            public String getDefaultCurrency() {
                return currentCurrency[0];
            }
        };

        DashboardViewModel viewModel = new DashboardViewModel(new Application(), repo, prefs, fixedClock);
        viewModel.getUiState().observeForever(state -> {});

        DashboardViewModel.DashboardUiState tndState = viewModel.getUiState().getValue();
        assertNotNull(tndState);
        assertEquals(1, tndState.getCurrencySummaries().size());
        assertEquals("TND", tndState.getCurrencySummaries().get(0).getCurrencyCode());
        assertTrue(tndState.getCurrencySummaries().get(0).getMonthlyAmountFormatted().contains("950,000"));

        // Change default currency in Settings to EUR and refresh
        currentCurrency[0] = "EUR";
        viewModel.refreshCurrency();

        DashboardViewModel.DashboardUiState eurState = viewModel.getUiState().getValue();
        assertNotNull(eurState);
        assertEquals(1, eurState.getCurrencySummaries().size());
        assertEquals("EUR", eurState.getCurrencySummaries().get(0).getCurrencyCode());
        assertTrue(eurState.getCurrencySummaries().get(0).getMonthlyAmountFormatted().contains("15,99"));
    }

    @Test
    public void testDashboardExcludesTrialsFromTotals_andFormatsTrialNote() {
        FakeSubDao fakeSubDao = new FakeSubDao(activeListLiveData, upcomingListLiveData);
        SubscriptionRepository repo = new SubscriptionRepository(fakeSubDao, new FakeCatDao(), new DirectExecutor());

        Category cat = new Category("Vidéo", 0xFF285644);
        Subscription regular = new Subscription.Builder()
                .id(1L).name("Fibre TT").amountMinor(100_000L).currency("TND")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 12, 10)).status(SubscriptionStatus.ACTIVE).build();
        Subscription trial = new Subscription.Builder()
                .id(2L).name("Shahid VIP").amountMinor(50_000L).currency("TND")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 12, 1))
                .isTrial(true).trialEndDate(LocalDate.of(2026, 12, 6))
                .nextDueDate(LocalDate.of(2026, 12, 6)).status(SubscriptionStatus.ACTIVE).build();
        List<SubscriptionWithCategory> items = List.of(
                new SubscriptionWithCategory(trial, cat),
                new SubscriptionWithCategory(regular, cat)
        );
        activeListLiveData.setValue(items);
        upcomingListLiveData.setValue(items);

        SubWatchPreferences prefs = new SubWatchPreferences() {
            @Override
            public String getDefaultCurrency() {
                return "TND";
            }
        };

        DashboardViewModel viewModel = new DashboardViewModel(new Application(), repo, prefs, fixedClock);
        viewModel.getUiState().observeForever(state -> {});

        DashboardViewModel.DashboardUiState state = viewModel.getUiState().getValue();
        assertNotNull(state);
        assertEquals(1, state.getCurrencySummaries().size());
        assertTrue(state.getCurrencySummaries().get(0).getMonthlyAmountFormatted().contains("100,000"));
        assertNotNull(state.getCurrencySummaries().get(0).getTrialNote());
        assertTrue(state.getCurrencySummaries().get(0).getTrialNote().contains("50,000"));
        assertEquals(1, state.getActiveTrialCount());
    }

    private static class DirectExecutor extends AbstractExecutorService {
        @Override public void shutdown() {}
        @NonNull @Override public List<Runnable> shutdownNow() { return Collections.emptyList(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, @NonNull TimeUnit unit) { return true; }
        @Override public void execute(@NonNull Runnable command) { command.run(); }
    }

    private static class FakeSubDao implements SubscriptionDao {
        private final LiveData<List<SubscriptionWithCategory>> active;
        private final LiveData<List<SubscriptionWithCategory>> upcoming;

        FakeSubDao(LiveData<List<SubscriptionWithCategory>> active, LiveData<List<SubscriptionWithCategory>> upcoming) {
            this.active = active;
            this.upcoming = upcoming;
        }

        @Override public long insert(Subscription subscription) { return 0; }
        @Override public List<Long> insertAll(List<Subscription> subscriptions) { return null; }
        @Override public int update(Subscription subscription) { return 0; }
        @Override public int delete(Subscription subscription) { return 0; }
        @Override public int deleteById(long id) { return 0; }
        @Override public int deleteAll() { return 0; }
        @Override public LiveData<Subscription> getSubscriptionById(long id) { return null; }
        @Override public Subscription getSubscriptionByIdSync(long id) { return null; }
        @Override public LiveData<List<Subscription>> getAllSubscriptions() { return null; }
        @Override public List<Subscription> getAllSubscriptionsSync() { return Collections.emptyList(); }
        @Override public LiveData<List<Subscription>> getSubscriptionsByStatus(SubscriptionStatus status) { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByDueDate() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByName() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByCost() { return null; }
        @Override public List<Subscription> getActiveSubscriptionsSync() { return Collections.emptyList(); }
        @Override public LiveData<SubscriptionWithCategory> getSubscriptionWithCategoryById(long id) { return null; }
        @Override public SubscriptionWithCategory getSubscriptionWithCategoryByIdSync(long id) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getAllSubscriptionsWithCategory() { return null; }
        @Override public List<SubscriptionWithCategory> getAllSubscriptionsWithCategorySync() { return Collections.emptyList(); }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatus(SubscriptionStatus status) { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByDueDate(SubscriptionStatus status) { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByName(SubscriptionStatus status) { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByCost(SubscriptionStatus status) { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByDueDate() { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByName() { return active; }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByCost() { return active; }
        @Override public LiveData<Integer> getActiveCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<Integer> getArchivedCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<Integer> getActiveTrialCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<List<Subscription>> getUpcomingSubscriptions(int limit) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getUpcomingSubscriptionsWithCategory(int limit) { return upcoming; }
        @Override public List<Subscription> getOverdueActiveSubscriptionsSync(LocalDate today) { return Collections.emptyList(); }
    }

    private static class FakeCatDao implements CategoryDao {
        @Override public long insert(Category category) { return 0; }
        @Override public List<Long> insertAll(List<Category> categories) { return Collections.emptyList(); }
        @Override public void insertAll(Category... categories) {}
        @Override public int update(Category category) { return 0; }
        @Override public int delete(Category category) { return 0; }
        @Override public int deleteById(long id) { return 0; }
        @Override public LiveData<List<Category>> getAllCategories() { return new MutableLiveData<>(Collections.emptyList()); }
        @Override public List<Category> getAllCategoriesSync() { return Collections.emptyList(); }
        @Override public LiveData<Category> getCategoryById(long id) { return null; }
        @Override public Category getCategoryByIdSync(long id) { return null; }
        @Override public Category getCategoryByNameSync(String name) { return null; }
        @Override public int count() { return 0; }
    }
}
