package com.example.subwatch.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class StatsCalculatorTest {

    @Test
    public void testStatsCalculationMatchesFigmaScenario_F15_RG9_D1_D2() {
        StatsCalculator calculator = new StatsCalculator();

        List<StatsCalculator.InputItem> items = List.of(
                new StatsCalculator.InputItem("Netflix", 1599L, "EUR", BillingCycle.MONTHLY, false, 1L, "Vidéo", 0xFF285644),
                new StatsCalculator.InputItem("Spotify Étudiant", 599L, "EUR", BillingCycle.MONTHLY, false, 2L, "Musique", 0xFF5E8A75),
                new StatsCalculator.InputItem("Google One", 199L, "EUR", BillingCycle.MONTHLY, false, 3L, "Cloud", 0xFF5B8A99),
                new StatsCalculator.InputItem("Notion", 1000L, "USD", BillingCycle.MONTHLY, false, 4L, "Logiciels", 0xFF6E7B91),
                new StatsCalculator.InputItem("Duolingo Super", 1299L, "EUR", BillingCycle.MONTHLY, true, 5L, "Éducation", 0xFF8A5A00)
        );

        StatsCalculator.Result result = calculator.calculate(items, "EUR", "Non classé", 0xFF5C675F);

        // Total: 1599 + 599 + 199 = 2397 minor units
        assertEquals(2397L, result.getTotalMonthlyMinor());
        assertEquals("EUR", result.getCurrency());

        // Category stats (3 categories)
        assertEquals(3, result.getCategoryStats().size());
        StatsCalculator.CategoryStat video = result.getCategoryStats().get(0);
        assertEquals("Vidéo", video.getCategoryName());
        assertEquals(1599L, video.getMonthlyCostMinor());
        assertEquals(66.7, video.getPercentage(), 0.1);

        StatsCalculator.CategoryStat musique = result.getCategoryStats().get(1);
        assertEquals("Musique", musique.getCategoryName());
        assertEquals(599L, musique.getMonthlyCostMinor());
        assertEquals(25.0, musique.getPercentage(), 0.1);

        StatsCalculator.CategoryStat cloud = result.getCategoryStats().get(2);
        assertEquals("Cloud", cloud.getCategoryName());
        assertEquals(199L, cloud.getMonthlyCostMinor());
        assertEquals(8.3, cloud.getPercentage(), 0.1);

        // Excluded: Notion (USD)
        assertEquals(1, result.getExcludedSubscriptions().size());
        assertEquals("Notion", result.getExcludedSubscriptions().get(0).getName());
        assertEquals(1000L, result.getExcludedSubscriptions().get(0).getAmountMinor());
        assertEquals("USD", result.getExcludedSubscriptions().get(0).getCurrency());

        // Top subscriptions: Netflix, Spotify, Google One
        assertEquals(3, result.getTopSubscriptions().size());
        assertEquals("Netflix", result.getTopSubscriptions().get(0).getName());
        assertEquals(1.0f, result.getTopSubscriptions().get(0).getRatioToMax(), 0.01f);
        assertEquals("Spotify Étudiant", result.getTopSubscriptions().get(1).getName());
        assertEquals("Google One", result.getTopSubscriptions().get(2).getName());
    }

    @Test
    public void testEmptyListProducesEmptyResult() {
        StatsCalculator calculator = new StatsCalculator();
        StatsCalculator.Result result = calculator.calculate(List.of(), "EUR", "Non classé", 0xFF5C675F);
        assertEquals(0L, result.getTotalMonthlyMinor());
        assertTrue(result.getCategoryStats().isEmpty());
        assertTrue(result.getTopSubscriptions().isEmpty());
        assertTrue(result.getExcludedSubscriptions().isEmpty());
    }
}
