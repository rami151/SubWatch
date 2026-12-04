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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;

public class SubscriptionsViewModelTest {

    private SubscriptionsViewModel viewModel;
    private MutableLiveData<List<SubscriptionWithCategory>> activeListLiveData;
    private MutableLiveData<List<SubscriptionWithCategory>> archivedListLiveData;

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

        activeListLiveData = new MutableLiveData<>(new ArrayList<>());
        archivedListLiveData = new MutableLiveData<>(new ArrayList<>());

        FakeSubDao fakeDao = new FakeSubDao(activeListLiveData, archivedListLiveData);
        FakeCatDao fakeCatDao = new FakeCatDao();
        SubscriptionRepository repository = new SubscriptionRepository(fakeDao, fakeCatDao, new DirectExecutorService());

        Clock clock = Clock.fixed(Instant.parse("2026-11-01T12:00:00Z"), ZoneOffset.UTC);
        Application app = new Application();
        viewModel = new SubscriptionsViewModel(app, repository, clock);
    }

    @After
    public void tearDown() {
        ArchTaskExecutor.getInstance().setDelegate(null);
    }

    @Test
    public void testFiltersByCategoryAndSearchQuery() {
        Category videoCat = new Category("Vidéo", 0xFFE53935);
        videoCat.setId(1L);
        Category musicCat = new Category("Musique", 0xFF1E88E5);
        musicCat.setId(2L);

        Subscription sub1 = new Subscription.Builder()
                .id(1L)
                .name("Netflix")
                .amountMinor(1599)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 11, 1))
                .status(SubscriptionStatus.ACTIVE)
                .categoryId(1L)
                .build();
        SubscriptionWithCategory item1 = new SubscriptionWithCategory(sub1, videoCat);

        Subscription sub2 = new Subscription.Builder()
                .id(2L)
                .name("Spotify")
                .amountMinor(1099)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 11, 5))
                .status(SubscriptionStatus.ACTIVE)
                .categoryId(2L)
                .build();
        SubscriptionWithCategory item2 = new SubscriptionWithCategory(sub2, musicCat);

        Subscription sub3 = new Subscription.Builder()
                .id(3L)
                .name("Prime Video")
                .amountMinor(699)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2026, 1, 1))
                .nextDueDate(LocalDate.of(2026, 11, 10))
                .status(SubscriptionStatus.ACTIVE)
                .categoryId(1L)
                .build();
        SubscriptionWithCategory item3 = new SubscriptionWithCategory(sub3, videoCat);

        List<SubscriptionWithCategory> list = List.of(item1, item2, item3);
        activeListLiveData.setValue(list);

        // Observe to activate MediatorLiveData
        viewModel.getSubscriptions().observeForever(items -> {});

        // Initially all 3 active items returned
        assertEquals(3, viewModel.getSubscriptions().getValue().size());

        // Filter by category Vidéo (id=1)
        viewModel.setCategoryFilter(1L);
        assertEquals(2, viewModel.getSubscriptions().getValue().size());

        // Search query "prime"
        viewModel.setSearchQuery("prime");
        assertEquals(1, viewModel.getSubscriptions().getValue().size());
        assertEquals("Prime Video", viewModel.getSubscriptions().getValue().get(0).getSubscription().getName());

        // Clear category filter, search query stays "prime"
        viewModel.setCategoryFilter(null);
        assertEquals(1, viewModel.getSubscriptions().getValue().size());

        // Clear search query
        viewModel.setSearchQuery("");
        assertEquals(3, viewModel.getSubscriptions().getValue().size());

        // Filter by uncategorized (-1L) -> should be 0 since all 3 have categories
        viewModel.setCategoryFilter(-1L);
        assertEquals(0, viewModel.getSubscriptions().getValue().size());

        // Switch to ARCHIVED status
        viewModel.setCategoryFilter(null);
        Subscription subArchived = new Subscription.Builder()
                .id(4L)
                .name("Canal+")
                .amountMinor(2499)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2025, 1, 1))
                .nextDueDate(LocalDate.of(2026, 1, 1))
                .status(SubscriptionStatus.ARCHIVED)
                .build();
        archivedListLiveData.setValue(List.of(new SubscriptionWithCategory(subArchived, null)));

        viewModel.setStatusFilter(SubscriptionStatus.ARCHIVED);
        assertEquals(1, viewModel.getSubscriptions().getValue().size());
        assertEquals("Canal+", viewModel.getSubscriptions().getValue().get(0).getSubscription().getName());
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
        private final LiveData<List<SubscriptionWithCategory>> archivedList;

        FakeSubDao(LiveData<List<SubscriptionWithCategory>> activeList,
                    LiveData<List<SubscriptionWithCategory>> archivedList) {
            this.activeList = activeList;
            this.archivedList = archivedList;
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
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByDueDate() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByName() { return null; }
        @Override public LiveData<List<Subscription>> getActiveSubscriptionsSortedByCost() { return null; }
        @Override public List<Subscription> getActiveSubscriptionsSync() { return null; }
        @Override public LiveData<SubscriptionWithCategory> getSubscriptionWithCategoryById(long id) { return null; }
        @Override public SubscriptionWithCategory getSubscriptionWithCategoryByIdSync(long id) { return null; }
        @Override public LiveData<List<SubscriptionWithCategory>> getAllSubscriptionsWithCategory() { return null; }
        @Override public List<SubscriptionWithCategory> getAllSubscriptionsWithCategorySync() { return Collections.emptyList(); }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatus(SubscriptionStatus status) {
            return status == SubscriptionStatus.ARCHIVED ? archivedList : activeList;
        }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByDueDate(SubscriptionStatus status) {
            return status == SubscriptionStatus.ARCHIVED ? archivedList : activeList;
        }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByName(SubscriptionStatus status) {
            return status == SubscriptionStatus.ARCHIVED ? archivedList : activeList;
        }
        @Override public LiveData<List<SubscriptionWithCategory>> getSubscriptionsWithCategoryByStatusSortedByCost(SubscriptionStatus status) {
            return status == SubscriptionStatus.ARCHIVED ? archivedList : activeList;
        }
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
