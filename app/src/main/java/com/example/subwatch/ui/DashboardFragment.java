package com.example.subwatch.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.subwatch.R;
import com.example.subwatch.databinding.FragmentDashboardBinding;
import com.example.subwatch.databinding.ItemDashboardCurrencyBinding;

import java.util.List;

/**
 * Dashboard screen displaying per-currency summaries, trial strip, upcoming subscriptions,
 * notification permission banner, and empty state (F12, F13, F14, D1).
 */
public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private DashboardViewModel viewModel;
    private UpcomingAdapter upcomingAdapter;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                updatePermissionBanner();
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this).get(DashboardViewModel.class);

        NavController navController = NavHostFragment.findNavController(this);

        // Upcoming RecyclerView setup
        upcomingAdapter = new UpcomingAdapter(viewModel.getClock(), item -> {
            Bundle args = new Bundle();
            args.putLong("subscriptionId", item.getSubscription().getId());
            navController.navigate(R.id.action_dashboard_to_fiche, args);
        });
        binding.recyclerUpcoming.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recyclerUpcoming.setAdapter(upcomingAdapter);

        // Empty state button
        binding.btnEmptyAdd.setOnClickListener(v ->
                navController.navigate(R.id.action_dashboard_to_formulaire));

        // Permission banner "Activer" button
        binding.btnActivateNotifications.setOnClickListener(v -> onActivateNotificationsClicked());

        // Observe UI state
        viewModel.getUiState().observe(getViewLifecycleOwner(), this::renderUiState);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refreshCurrency();
        }
        updatePermissionBanner();
    }

    private void renderUiState(DashboardViewModel.DashboardUiState state) {
        if (state == null || state.isEmpty()) {
            binding.layoutEmptyState.setVisibility(View.VISIBLE);
            binding.scrollDashboardContent.setVisibility(View.GONE);
            return;
        }

        binding.layoutEmptyState.setVisibility(View.GONE);
        binding.scrollDashboardContent.setVisibility(View.VISIBLE);

        // Render Currency summaries
        binding.layoutCurrencies.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (DashboardViewModel.CurrencySummary summary : state.getCurrencySummaries()) {
            ItemDashboardCurrencyBinding cardBinding = ItemDashboardCurrencyBinding.inflate(
                    inflater, binding.layoutCurrencies, false
            );
            cardBinding.textCurrencyCode.setText(summary.getCurrencyCode());
            cardBinding.textMonthlyAmount.setText(summary.getMonthlyAmountFormatted());
            cardBinding.textAnnualAmount.setText(summary.getAnnualAmountFormatted());

            if (summary.getTrialNote() != null) {
                cardBinding.textTrialNote.setText(summary.getTrialNote());
                cardBinding.textTrialNote.setVisibility(View.VISIBLE);
            } else {
                cardBinding.textTrialNote.setVisibility(View.GONE);
            }
            binding.layoutCurrencies.addView(cardBinding.getRoot());
        }

        // Render Trial Strip
        int trialCount = state.getActiveTrialCount();
        if (trialCount > 0) {
            binding.cardTrialStrip.setVisibility(View.VISIBLE);
            String countText = getString(
                    trialCount == 1 ? R.string.dashboard_trial_count_singular : R.string.dashboard_trial_count_plural,
                    trialCount
            );
            binding.textTrialCount.setText(countText);
            binding.textTrialEndRemaining.setText(state.getNextTrialRemainingText());
        } else {
            binding.cardTrialStrip.setVisibility(View.GONE);
        }

        // Render Upcoming list
        int upcomingCount = state.getUpcomingSubscriptions().size();
        String upcomingCountText = getString(
                upcomingCount <= 1 ? R.string.dashboard_upcoming_count_singular : R.string.dashboard_upcoming_count_plural,
                upcomingCount
        );
        binding.textUpcomingCount.setText(upcomingCountText);
        upcomingAdapter.submitList(state.getUpcomingSubscriptions());
    }

    private void updatePermissionBanner() {
        if (binding == null) return;

        boolean granted = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted = ContextCompat.checkSelfPermission(
                    requireContext(), Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED;
        }
        boolean enabled = NotificationManagerCompat.from(requireContext()).areNotificationsEnabled();

        boolean showBanner = !(granted && enabled);
        binding.cardPermissionBanner.setVisibility(showBanner ? View.VISIBLE : View.GONE);
    }

    private void onActivateNotificationsClicked() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                return;
            }
        }
        // Open system notification settings
        try {
            Intent intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().getPackageName());
            startActivity(intent);
        } catch (Exception e) {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", requireContext().getPackageName(), null));
            startActivity(intent);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
