package com.example.subwatch.ui;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.subwatch.R;
import com.example.subwatch.databinding.FragmentStatsBinding;
import com.example.subwatch.databinding.ItemStatCategoryBinding;
import com.example.subwatch.databinding.ItemStatTopSubscriptionBinding;
import com.example.subwatch.domain.AmountFormatter;
import com.example.subwatch.domain.StatsCalculator;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Fragment displaying statistics: monthly category breakdown with Canvas donut chart (F15),
 * notice for excluded currencies (RG9, D2), and top 5 most expensive subscriptions.
 */
public class StatsFragment extends Fragment {

    private FragmentStatsBinding binding;
    private StatsViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentStatsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(StatsViewModel.class);

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getStatsResult().observe(getViewLifecycleOwner(), this::bindStats);
    }

    private void bindStats(@Nullable StatsCalculator.Result result) {
        if (result == null || (result.getCategoryStats().isEmpty() && result.getTotalMonthlyMinor() == 0)) {
            binding.layoutStatsContent.setVisibility(View.GONE);
            binding.layoutStatsEmpty.setVisibility(View.VISIBLE);
            String currency = result != null ? result.getCurrency() : viewModel.getDefaultCurrency();
            binding.textEmptySubtitle.setText(getString(R.string.stats_empty_subtitle, currency));
            return;
        }

        binding.layoutStatsContent.setVisibility(View.VISIBLE);
        binding.layoutStatsEmpty.setVisibility(View.GONE);

        String currency = result.getCurrency();

        // Subtitle & Header
        binding.textStatsSubtitle.setText(getString(R.string.stats_subtitle, currency));
        binding.textMonthlySpendingTitle.setText(getString(R.string.stats_monthly_spending, currency));
        binding.textTotalMonthlyAmount.setText(AmountFormatter.formatForDisplay(result.getTotalMonthlyMinor(), currency));
        binding.textCurrencyCode.setText(currency);

        // Donut Chart slices & Legend
        List<PieChartView.Slice> slices = new ArrayList<>();
        binding.layoutCategoryLegend.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (StatsCalculator.CategoryStat catStat : result.getCategoryStats()) {
            float sweepAngle = (float) (catStat.getPercentage() * 360.0 / 100.0);
            slices.add(new PieChartView.Slice(sweepAngle, catStat.getColor()));

            ItemStatCategoryBinding catBinding = ItemStatCategoryBinding.inflate(
                    inflater, binding.layoutCategoryLegend, false);

            if (catBinding.viewCategoryColor.getBackground() instanceof GradientDrawable) {
                ((GradientDrawable) catBinding.viewCategoryColor.getBackground().mutate())
                        .setColor(catStat.getColor());
            } else {
                catBinding.viewCategoryColor.setBackgroundColor(catStat.getColor());
            }

            catBinding.textCategoryName.setText(catStat.getCategoryName());
            String formattedCost = AmountFormatter.formatForDisplay(catStat.getMonthlyCostMinor(), currency);
            String percentageAndCost = String.format(Locale.FRANCE, "%.1f %% · %s", catStat.getPercentage(), formattedCost);
            catBinding.textCategoryPercentageAndCost.setText(percentageAndCost);

            binding.layoutCategoryLegend.addView(catBinding.getRoot());
        }
        binding.pieChartView.setSlices(slices);

        // Excluded currencies notice (RG9, D2)
        List<StatsCalculator.ExcludedSubscription> excluded = result.getExcludedSubscriptions();
        if (excluded.isEmpty()) {
            binding.cardExcludedNotice.setVisibility(View.GONE);
        } else {
            binding.cardExcludedNotice.setVisibility(View.VISIBLE);
            if (excluded.size() == 1) {
                StatsCalculator.ExcludedSubscription item = excluded.get(0);
                String formatted = AmountFormatter.formatForDisplay(item.getAmountMinor(), item.getCurrency());
                binding.textExcludedNotice.setText(getString(
                        R.string.stats_excluded_notice_single,
                        1,
                        item.getCurrency(),
                        item.getName(),
                        formatted
                ));
            } else {
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < excluded.size(); i++) {
                    if (i > 0) names.append(", ");
                    StatsCalculator.ExcludedSubscription item = excluded.get(i);
                    names.append(item.getName()).append(" (")
                            .append(AmountFormatter.formatForDisplay(item.getAmountMinor(), item.getCurrency()))
                            .append(")");
                }
                binding.textExcludedNotice.setText(getString(
                        R.string.stats_excluded_notice_multiple,
                        excluded.size(),
                        names.toString()
                ));
            }
        }

        // Top 5 ranking
        binding.layoutTopSubscriptions.removeAllViews();
        for (StatsCalculator.TopSubscription topSub : result.getTopSubscriptions()) {
            ItemStatTopSubscriptionBinding topBinding = ItemStatTopSubscriptionBinding.inflate(
                    inflater, binding.layoutTopSubscriptions, false);

            topBinding.textTopSubName.setText(topSub.getName());
            topBinding.textTopSubAmount.setText(AmountFormatter.formatForDisplay(topSub.getMonthlyCostMinor(), currency));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (6 * getResources().getDisplayMetrics().density));
            lp.weight = topSub.getRatioToMax();
            topBinding.viewTopSubBar.setLayoutParams(lp);

            binding.layoutTopSubscriptions.addView(topBinding.getRoot());
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
