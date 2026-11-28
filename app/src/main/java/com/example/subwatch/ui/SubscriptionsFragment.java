package com.example.subwatch.ui;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.databinding.FragmentSubscriptionsBinding;
import com.example.subwatch.domain.SubscriptionStatus;
import com.google.android.material.chip.Chip;

import java.util.List;

/**
 * Fragment listing active or archived subscriptions with sorting, filtering chips, search, and extended FAB (F5, F6).
 */
public class SubscriptionsFragment extends Fragment {

    private FragmentSubscriptionsBinding binding;
    private SubscriptionsViewModel viewModel;
    private SubscriptionAdapter adapter;
    private NavController navController;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSubscriptionsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(SubscriptionsViewModel.class);
        navController = NavHostFragment.findNavController(this);

        setupRecyclerView();
        setupSearch();
        setupChips();
        setupActions();
        observeViewModel();
    }

    private void setupRecyclerView() {
        adapter = new SubscriptionAdapter(viewModel.getClock(), item -> {
            Bundle args = new Bundle();
            args.putLong("subscriptionId", item.getSubscription().getId());
            navController.navigate(R.id.action_subscriptions_to_fiche, args);
        });

        binding.recyclerViewSubscriptions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerViewSubscriptions.setAdapter(adapter);
    }

    private void setupSearch() {
        binding.editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String text = s != null ? s.toString() : "";
                binding.buttonClearSearch.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
                viewModel.setSearchQuery(text);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.buttonClearSearch.setOnClickListener(v -> binding.editSearch.setText(""));
    }

    private void setupChips() {
        binding.chipGroupStatus.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipArchived)) {
                viewModel.setStatusFilter(SubscriptionStatus.ARCHIVED);
            } else {
                viewModel.setStatusFilter(SubscriptionStatus.ACTIVE);
            }
        });

        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                viewModel.setCategoryFilter(null);
            } else {
                int id = checkedIds.get(0);
                Chip chip = group.findViewById(id);
                if (chip != null && chip.getTag() instanceof Long) {
                    viewModel.setCategoryFilter((Long) chip.getTag());
                }
            }
        });
    }

    private void setupActions() {
        binding.buttonSort.setOnClickListener(this::showSortMenu);

        View.OnClickListener addListener = v -> {
            Bundle args = new Bundle();
            args.putLong("subscriptionId", -1L);
            navController.navigate(R.id.action_subscriptions_to_formulaire, args);
        };
        binding.fabAdd.setOnClickListener(addListener);
        binding.buttonEmptyAdd.setOnClickListener(addListener);
    }

    private void showSortMenu(View anchor) {
        PopupMenu popup = new PopupMenu(requireContext(), anchor);
        popup.inflate(R.menu.menu_sort);
        popup.setOnMenuItemClickListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.sort_due_date) {
                viewModel.setSortMode(SubscriptionsViewModel.SortMode.DUE_DATE);
                return true;
            } else if (itemId == R.id.sort_name) {
                viewModel.setSortMode(SubscriptionsViewModel.SortMode.NAME);
                return true;
            } else if (itemId == R.id.sort_cost) {
                viewModel.setSortMode(SubscriptionsViewModel.SortMode.COST);
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void observeViewModel() {
        viewModel.getSortMode().observe(getViewLifecycleOwner(), mode -> {
            if (mode == null) return;
            int stringRes = switch (mode) {
                case NAME -> R.string.sort_by_name;
                case COST -> R.string.sort_by_cost;
                default -> R.string.sort_by_due_date;
            };
            binding.textSortMode.setText(stringRes);
        });

        viewModel.getStatusFilter().observe(getViewLifecycleOwner(), status -> updateCountDisplay());
        viewModel.getActiveCount().observe(getViewLifecycleOwner(), count -> updateCountDisplay());
        viewModel.getArchivedCount().observe(getViewLifecycleOwner(), count -> updateCountDisplay());

        viewModel.getAllCategories().observe(getViewLifecycleOwner(), this::populateCategoryChips);

        viewModel.getSubscriptions().observe(getViewLifecycleOwner(), subscriptions -> {
            boolean isEmpty = subscriptions == null || subscriptions.isEmpty();
            if (isEmpty) {
                binding.layoutSortBar.setVisibility(View.GONE);
                binding.recyclerViewSubscriptions.setVisibility(View.GONE);
                binding.layoutEmptyState.setVisibility(View.VISIBLE);
                adapter.submitList(null);

                String search = viewModel.getSearchQuery().getValue();
                Long catFilter = viewModel.getCategoryFilter().getValue();
                SubscriptionStatus status = viewModel.getStatusFilter().getValue();

                boolean isFiltering = (search != null && !search.trim().isEmpty()) || catFilter != null;
                if (isFiltering) {
                    binding.textEmptyTitle.setText(R.string.empty_search_title);
                    binding.textEmptySubtitle.setText(R.string.empty_search_subtitle);
                    binding.buttonEmptyAdd.setVisibility(View.GONE);
                } else if (status == SubscriptionStatus.ARCHIVED) {
                    binding.textEmptyTitle.setText(R.string.empty_archived_title);
                    binding.textEmptySubtitle.setText(R.string.empty_archived_subtitle);
                    binding.buttonEmptyAdd.setVisibility(View.GONE);
                } else {
                    binding.textEmptyTitle.setText(R.string.empty_subscriptions_title);
                    binding.textEmptySubtitle.setText(R.string.empty_subscriptions_subtitle);
                    binding.buttonEmptyAdd.setVisibility(View.VISIBLE);
                }
            } else {
                binding.layoutSortBar.setVisibility(View.VISIBLE);
                binding.recyclerViewSubscriptions.setVisibility(View.VISIBLE);
                binding.layoutEmptyState.setVisibility(View.GONE);
                adapter.submitList(subscriptions);
            }
        });
    }

    private void updateCountDisplay() {
        SubscriptionStatus status = viewModel.getStatusFilter().getValue();
        if (status == SubscriptionStatus.ARCHIVED) {
            Integer count = viewModel.getArchivedCount().getValue();
            int archived = count != null ? count : 0;
            if (archived <= 1) {
                binding.textActiveCount.setText(getString(R.string.archived_count_singular, archived));
            } else {
                binding.textActiveCount.setText(getString(R.string.archived_count_plural, archived));
            }
        } else {
            Integer count = viewModel.getActiveCount().getValue();
            int active = count != null ? count : 0;
            if (active <= 1) {
                binding.textActiveCount.setText(getString(R.string.active_count_singular, active));
            } else {
                binding.textActiveCount.setText(getString(R.string.active_count_plural, active));
            }
        }
    }

    private void populateCategoryChips(@Nullable List<Category> categories) {
        binding.chipGroupCategories.removeAllViews();
        if (categories != null) {
            for (Category cat : categories) {
                Chip chip = new Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle);
                chip.setId(View.generateViewId());
                chip.setText(cat.getName());
                chip.setCheckable(true);
                chip.setTag(cat.getId());
                binding.chipGroupCategories.addView(chip);
            }
        }
        // "Non classé" chip
        Chip unclassifiedChip = new Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle);
        unclassifiedChip.setId(View.generateViewId());
        unclassifiedChip.setText(R.string.category_uncategorized);
        unclassifiedChip.setCheckable(true);
        unclassifiedChip.setTag(-1L);
        binding.chipGroupCategories.addView(unclassifiedChip);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
