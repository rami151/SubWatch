package com.example.subwatch.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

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
import com.example.subwatch.domain.StatsCalculator;
import com.example.subwatch.domain.SubscriptionStatus;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;

public class StatsViewModelTest {

    private MutableLiveData<List<SubscriptionWithCategory>> activeListLiveData;

    @Before
    public void setUp() {
        ArchTaskExecutor.getInstance().setDelegate(new TaskExecutor() {
            @Override
            public void executeOnDiskIO(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public void postToMainThread(@NonNull Runnable runnable) {
                runnable.run();
            }

            @Override
            public boolean isMainThread() {
                return true;
            }
        });

        activeListLiveData = new MutableLiveData<>(Collections.emptyList());
    }

    @After
    public void tearDown() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void testStatsViewModelTransformsSubscriptions() {
        FakeSubDao fakeDao = new FakeSubDao(activeListLiveData);
        FakeCatDao fakeCatDao = new FakeCatDao();
        SubscriptionRepository repository = new SubscriptionRepository(fakeDao, fakeCatDao, new DirectExecutorService());

        Category videoCat = new Category("Vidéo", 0xFF285644);
        Subscription sub = new Subscription.Builder()
                .id(1L)
                .name("Netflix")
                .amountMinor(1599L)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 11, 1))
                .status(SubscriptionStatus.ACTIVE)
                .build();
        activeListLiveData.setValue(List.of(new SubscriptionWithCategory(sub, videoCat)));

        Application app = new Application();

        SubWatchPreferences prefs = new SubWatchPreferences() {
            @Override
            public String getDefaultCurrency() {
                return "EUR";
            }
        };

        StatsViewModel viewModel = new StatsViewModel(app, repository, prefs, "Non classé");
        viewModel.getStatsResult().observeForever(result -> {});

        StatsCalculator.Result result = viewModel.getStatsResult().getValue();
        assertNotNull(result);
        assertEquals(1599L, result.getTotalMonthlyMinor());
        assertEquals(1, result.getCategoryStats().size());
        assertEquals("Vidéo", result.getCategoryStats().get(0).getCategoryName());
        assertEquals(1, result.getTopSubscriptions().size());
        assertEquals("Netflix", result.getTopSubscriptions().get(0).getName());
    }

    @Test
    public void testRefreshCurrencyRecomputesStatsWhenDefaultCurrencyChanges() {
        FakeSubDao fakeDao = new FakeSubDao(activeListLiveData);
        FakeCatDao fakeCatDao = new FakeCatDao();
        SubscriptionRepository repository = new SubscriptionRepository(fakeDao, fakeCatDao, new DirectExecutorService());

        Category videoCat = new Category("Vidéo", 0xFF285644);
        Category otherCat = new Category("Autre", 0xFF5C675F);
        Subscription eurSub = new Subscription.Builder()
                .id(1L).name("Disney+").amountMinor(899L).currency("EUR")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 12, 1)).status(SubscriptionStatus.ACTIVE).build();
        Subscription tndSub = new Subscription.Builder()
                .id(2L).name("Loyer Appartement").amountMinor(950_000L).currency("TND")
                .billingCycle(BillingCycle.MONTHLY).startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 12, 1)).status(SubscriptionStatus.ACTIVE).build();
        activeListLiveData.setValue(List.of(
                new SubscriptionWithCategory(eurSub, videoCat),
                new SubscriptionWithCategory(tndSub, otherCat)
        ));

        final String[] currentCurrency = {"EUR"};
        SubWatchPreferences prefs = new SubWatchPreferences() {
            @Override
            public String getDefaultCurrency() {
                return currentCurrency[0];
            }
        };

        StatsViewModel viewModel = new StatsViewModel(new Application(), repository, prefs, "Non classé");
        viewModel.getStatsResult().observeForever(result -> {});

        assertEquals("EUR", viewModel.getStatsResult().getValue().getCurrency());
        assertEquals(899L, viewModel.getStatsResult().getValue().getTotalMonthlyMinor());

        // Simulate user changing default currency to TND in Paramètres and returning to Statistiques
        currentCurrency[0] = "TND";
        viewModel.refreshCurrency();

        assertEquals("TND", viewModel.getStatsResult().getValue().getCurrency());
        assertEquals(950_000L, viewModel.getStatsResult().getValue().getTotalMonthlyMinor());
        assertEquals("Loyer Appartement", viewModel.getStatsResult().getValue().getTopSubscriptions().get(0).getName());
    }

    private static class DirectExecutorService implements ExecutorService {
        @Override public void shutdown() {}
        @NonNull @Override public List<Runnable> shutdownNow() { return Collections.emptyList(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, @NonNull java.util.concurrent.TimeUnit unit) { return true; }
        @NonNull @Override public <T> java.util.concurrent.Future<T> submit(@NonNull java.util.concurrent.Callable<T> task) { return null; }
        @NonNull @Override public <T> java.util.concurrent.Future<T> submit(@NonNull Runnable task, T result) { return null; }
        @NonNull @Override public java.util.concurrent.Future<?> submit(@NonNull Runnable task) { task.run(); return null; }
        @NonNull @Override public <T> List<java.util.concurrent.Future<T>> invokeAll(@NonNull java.util.Collection<? extends java.util.concurrent.Callable<T>> tasks) { return null; }
        @NonNull @Override public <T> List<java.util.concurrent.Future<T>> invokeAll(@NonNull java.util.Collection<? extends java.util.concurrent.Callable<T>> tasks, long timeout, @NonNull java.util.concurrent.TimeUnit unit) { return null; }
        @NonNull @Override public <T> T invokeAny(@NonNull java.util.Collection<? extends java.util.concurrent.Callable<T>> tasks) { return null; }
        @Override public <T> T invokeAny(@NonNull java.util.Collection<? extends java.util.concurrent.Callable<T>> tasks, long timeout, @NonNull java.util.concurrent.TimeUnit unit) { return null; }
        @Override public void execute(@NonNull Runnable command) { command.run(); }
    }

    private static class FakeSubDao implements SubscriptionDao {
        private final LiveData<List<SubscriptionWithCategory>> activeList;

        FakeSubDao(LiveData<List<SubscriptionWithCategory>> activeList) {
            this.activeList = activeList;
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
        @Override public List<Subscription> getAllSubscriptionsSync() { return null; }
        @Override public LiveData<List<Subscription>> getSubscriptionsByStatus(SubscriptionStatus status) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatus(SubscriptionStatus status) { return activeList; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByDueDate(SubscriptionStatus status) { return activeList; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByName(SubscriptionStatus status) { return activeList; }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByCost(SubscriptionStatus status) { return activeList; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByDueDate() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByName() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByCost() { return null; }
        @Override public List<Subscription> getActiveSubscriptionsSync() { return null; }
        @Override public LiveData<SubscriptionWithCategory> getSubscriptionWithCategoryById(long id) { return null; }
        @Override public SubscriptionWithCategory getSubscriptionWithCategoryByIdSync(long id) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getAllSubscriptionsWithCategory() { return activeList; }
        @Override public List<SubscriptionWithCategory> getAllSubscriptionsWithCategorySync() { return Collections.emptyList(); }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByDueDate() { return activeList; }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByName() { return activeList; }
        @Override public LiveData<List<SubscriptionWithCategory>> getActiveSubscriptionsWithCategorySortedByCost() { return activeList; }
        @Override public LiveData<Integer> getActiveCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<Integer> getArchivedCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<Integer> getActiveTrialCount() { return new MutableLiveData<>(0); }
        @Override public LiveData<List<Subscription>> getUpcomingSubscriptions(int limit) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getUpcomingSubscriptionsWithCategory(int limit) { return null; }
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
