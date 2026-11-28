package com.example.subwatch.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java calculation logic for Statistiques (F15, RG9, D1, D2).
 * Excludes trials (D1).
 * Consolidates only subscriptions in the default currency (RG9, D2).
 * Produces category percentages, monthly spending, top 5 most expensive subscriptions,
 * and names excluded non-default currency subscriptions.
 */
public class StatsCalculator {

    public static class CategoryStat {
        private final String categoryName;
        private final int color;
        private final long monthlyCostMinor;
        private final double percentage;

        public CategoryStat(String categoryName, int color, long monthlyCostMinor, double percentage) {
            this.categoryName = categoryName;
            this.color = color;
            this.monthlyCostMinor = monthlyCostMinor;
            this.percentage = percentage;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public int getColor() {
            return color;
        }

        public long getMonthlyCostMinor() {
            return monthlyCostMinor;
        }

        public double getPercentage() {
            return percentage;
        }
    }

    public static class TopSubscription {
        private final String name;
        private final long monthlyCostMinor;
        private final String currency;
        private final float ratioToMax;

        public TopSubscription(String name, long monthlyCostMinor, String currency, float ratioToMax) {
            this.name = name;
            this.monthlyCostMinor = monthlyCostMinor;
            this.currency = currency;
            this.ratioToMax = ratioToMax;
        }

        public String getName() {
            return name;
        }

        public long getMonthlyCostMinor() {
            return monthlyCostMinor;
        }

        public String getCurrency() {
            return currency;
        }

        public float getRatioToMax() {
            return ratioToMax;
        }
    }

    public static class ExcludedSubscription {
        private final String name;
        private final long amountMinor;
        private final String currency;

        public ExcludedSubscription(String name, long amountMinor, String currency) {
            this.name = name;
            this.amountMinor = amountMinor;
            this.currency = currency;
        }

        public String getName() {
            return name;
        }

        public long getAmountMinor() {
            return amountMinor;
        }

        public String getCurrency() {
            return currency;
        }
    }

    public static class Result {
        private final String currency;
        private final long totalMonthlyMinor;
        private final List<CategoryStat> categoryStats;
        private final List<TopSubscription> topSubscriptions;
        private final List<ExcludedSubscription> excludedSubscriptions;

        public Result(String currency,
                      long totalMonthlyMinor,
                      List<CategoryStat> categoryStats,
                      List<TopSubscription> topSubscriptions,
                      List<ExcludedSubscription> excludedSubscriptions) {
            this.currency = currency;
            this.totalMonthlyMinor = totalMonthlyMinor;
            this.categoryStats = categoryStats;
            this.topSubscriptions = topSubscriptions;
            this.excludedSubscriptions = excludedSubscriptions;
        }

        public String getCurrency() {
            return currency;
        }

        public long getTotalMonthlyMinor() {
            return totalMonthlyMinor;
        }

        public List<CategoryStat> getCategoryStats() {
            return categoryStats;
        }

        public List<TopSubscription> getTopSubscriptions() {
            return topSubscriptions;
        }

        public List<ExcludedSubscription> getExcludedSubscriptions() {
            return excludedSubscriptions;
        }
    }

    public static class InputItem {
        private final String name;
        private final long amountMinor;
        private final String currency;
        private final BillingCycle cycle;
        private final boolean isTrial;
        private final Long categoryId;
        private final String categoryName;
        private final int categoryColor;

        public InputItem(String name, long amountMinor, String currency, BillingCycle cycle,
                         boolean isTrial, Long categoryId, String categoryName, int categoryColor) {
            this.name = name;
            this.amountMinor = amountMinor;
            this.currency = currency;
            this.cycle = cycle;
            this.isTrial = isTrial;
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.categoryColor = categoryColor;
        }

        public String getName() { return name; }
        public long getAmountMinor() { return amountMinor; }
        public String getCurrency() { return currency; }
        public BillingCycle getCycle() { return cycle; }
        public boolean isTrial() { return isTrial; }
        public Long getCategoryId() { return categoryId; }
        public String getCategoryName() { return categoryName; }
        public int getCategoryColor() { return categoryColor; }
    }

    public Result calculate(List<InputItem> items, String defaultCurrency, String uncategorizedLabel, int defaultCategoryColor) {
        if (items == null) {
            return new Result(defaultCurrency, 0L, Collections.emptyList(), Collections.emptyList(), Collections.emptyList());
        }

        List<InputItem> included = new ArrayList<>();
        List<ExcludedSubscription> excluded = new ArrayList<>();

        for (InputItem item : items) {
            // Exclude trials from totals and statistics (D1)
            if (item.isTrial) {
                continue;
            }
            if (defaultCurrency != null && defaultCurrency.equalsIgnoreCase(item.currency)) {
                included.add(item);
            } else {
                excluded.add(new ExcludedSubscription(item.name, item.amountMinor, item.currency));
            }
        }

        if (included.isEmpty()) {
            return new Result(defaultCurrency, 0L, Collections.emptyList(), Collections.emptyList(), excluded);
        }

        CostCalculator costCalculator = new CostCalculator();

        class CatAccumulator {
            String name;
            int color;
            long annualMinor;
        }
        Map<String, CatAccumulator> catMap = new LinkedHashMap<>();
        long totalAnnualMinor = 0;

        class SubMonthly {
            String name;
            long monthlyMinor;
            long annualMinor;
        }
        List<SubMonthly> subMonthlyList = new ArrayList<>();

        for (InputItem item : included) {
            long annual = costCalculator.annualCostMinorUnits(item.amountMinor, item.cycle);
            totalAnnualMinor += annual;

            String catKey = item.categoryId != null ? String.valueOf(item.categoryId) : "__uncategorized__";
            CatAccumulator acc = catMap.get(catKey);
            if (acc == null) {
                acc = new CatAccumulator();
                acc.name = (item.categoryName != null && !item.categoryName.trim().isEmpty())
                        ? item.categoryName
                        : uncategorizedLabel;
                acc.color = item.categoryId != null ? item.categoryColor : defaultCategoryColor;
                acc.annualMinor = 0;
                catMap.put(catKey, acc);
            }
            acc.annualMinor += annual;

            SubMonthly sm = new SubMonthly();
            sm.name = item.name;
            sm.annualMinor = annual;
            sm.monthlyMinor = Math.round((double) annual / 12.0);
            subMonthlyList.add(sm);
        }

        long totalMonthlyMinor = Math.round((double) totalAnnualMinor / 12.0);

        List<CatAccumulator> sortedCategories = new ArrayList<>(catMap.values());
        sortedCategories.sort((a, b) -> Long.compare(b.annualMinor, a.annualMinor));

        List<CategoryStat> categoryStats = new ArrayList<>();
        for (CatAccumulator acc : sortedCategories) {
            long catMonthlyMinor = Math.round((double) acc.annualMinor / 12.0);
            double percentage = totalAnnualMinor > 0
                    ? ((double) acc.annualMinor * 100.0) / (double) totalAnnualMinor
                    : 0.0;
            categoryStats.add(new CategoryStat(acc.name, acc.color, catMonthlyMinor, percentage));
        }

        subMonthlyList.sort((a, b) -> Long.compare(b.annualMinor, a.annualMinor));
        int limit = Math.min(5, subMonthlyList.size());
        long maxMonthly = limit > 0 ? subMonthlyList.get(0).monthlyMinor : 1;
        if (maxMonthly <= 0) maxMonthly = 1;

        List<TopSubscription> top5 = new ArrayList<>();
        for (int i = 0; i < limit; i++) {
            SubMonthly sm = subMonthlyList.get(i);
            float ratio = (float) sm.monthlyMinor / (float) maxMonthly;
            top5.add(new TopSubscription(sm.name, sm.monthlyMinor, defaultCurrency, Math.min(1.0f, Math.max(0.08f, ratio))));
        }

        return new Result(defaultCurrency, totalMonthlyMinor, categoryStats, top5, excluded);
    }
}
