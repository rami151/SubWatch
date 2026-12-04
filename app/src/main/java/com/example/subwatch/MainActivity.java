package com.example.subwatch;

import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;

import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.databinding.ActivityMainBinding;
import com.example.subwatch.notification.NotificationChannelHelper;
import com.example.subwatch.worker.ReminderScheduler;

import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private NavController navController;
    private int lastBottomSystemInset = 0;
    private int lastBottomImeInset = 0;

    /** IDs of the three top-level (bottom-nav) destinations. */
    private static final Set<Integer> TOP_LEVEL_IDS = Set.of(
            R.id.dashboardFragment,
            R.id.subscriptionsFragment,
            R.id.statsFragment
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SubWatchPreferences preferences = new SubWatchPreferences(this);
        SubWatchPreferences.applyTheme(preferences.getThemeMode());

        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Create notification channel (required since Android 8)
        NotificationChannelHelper.createChannel(this);

        // Schedule daily reminders if not already scheduled (D3, RG13)
        ReminderScheduler.scheduleInitial(this);

        // Recalculate passed due dates on application launch (RG6, D5)
        SubscriptionRepository.getInstance(getApplication()).recalculateOverdueSubscriptions(null);

        // Edge-to-edge insets
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            lastBottomSystemInset = systemBars.bottom;
            lastBottomImeInset = ime.bottom;
            applyBottomInsets();
            return insets;
        });

        // Navigation setup
        NavHostFragment navHost = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        navController = navHost.getNavController();

        // Top-level destinations: no back arrow, show gear icon
        AppBarConfiguration appBarConfig = new AppBarConfiguration.Builder(TOP_LEVEL_IDS).build();

        // Wire toolbar + collapsing toolbar to NavController
        NavigationUI.setupWithNavController(
                binding.collapsingToolbar, binding.toolbar, navController, appBarConfig);

        // Wire bottom nav tabs to NavController
        binding.tabDashboard.setOnClickListener(v -> navigateToTab(R.id.dashboardFragment));
        binding.tabSubscriptions.setOnClickListener(v -> navigateToTab(R.id.subscriptionsFragment));
        binding.tabStats.setOnClickListener(v -> navigateToTab(R.id.statsFragment));

        // React to every destination change
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int destId = destination.getId();
            boolean isTopLevel = TOP_LEVEL_IDS.contains(destId);
            boolean isFormulaire = destId == R.id.formulaireFragment;
            boolean isSettings = destId == R.id.settingsFragment;
            boolean isFiche = destId == R.id.ficheFragment;

            // --- Bottom bar active tab selection ---
            binding.tabDashboard.setSelected(destId == R.id.dashboardFragment);
            binding.tabSubscriptions.setSelected(destId == R.id.subscriptionsFragment);
            binding.tabStats.setSelected(destId == R.id.statsFragment);

            // --- Bottom bar visibility ---
            // Hide on Formulaire and Paramètres
            binding.bottomNav.setVisibility(
                    (isFormulaire || isSettings) ? View.GONE : View.VISIBLE);
            applyBottomInsets();

            // --- Toolbar navigation icon ---
            binding.toolbar.setNavigationIcon(null);
            binding.toolbar.setNavigationOnClickListener(null);

            if (isTopLevel) {
                // Gear icon on the three main tabs
                binding.toolbar.setNavigationIcon(null);
                binding.toolbar.getMenu().clear();
                binding.toolbar.inflateMenu(R.menu.toolbar_settings);
                binding.toolbar.setOnMenuItemClickListener(item -> {
                    if (item.getItemId() == R.id.action_settings) {
                        navController.navigate(R.id.settingsFragment);
                        return true;
                    }
                    return false;
                });
            } else if (isFormulaire) {
                // Close (X) icon
                binding.toolbar.getMenu().clear();
                binding.toolbar.setNavigationIcon(R.drawable.ic_close);
                binding.toolbar.setNavigationContentDescription(R.string.cd_close);
                binding.toolbar.setNavigationOnClickListener(v -> navController.navigateUp());
            } else if (isFiche || isSettings) {
                // Back arrow
                binding.toolbar.getMenu().clear();
                binding.toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
                binding.toolbar.setNavigationContentDescription(R.string.cd_back);
                binding.toolbar.setNavigationOnClickListener(v -> navController.navigateUp());
            }

            // Expand the app bar when switching destinations
            binding.appBarLayout.setExpanded(true, true);
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        return navController.navigateUp() || super.onSupportNavigateUp();
    }

    private void applyBottomInsets() {
        if (binding.bottomNav.getVisibility() == View.VISIBLE) {
            binding.bottomNav.setPadding(0, 0, 0, lastBottomSystemInset);
            binding.navHostFragment.setPadding(0, 0, 0, 0);
        } else {
            binding.bottomNav.setPadding(0, 0, 0, 0);
            binding.navHostFragment.setPadding(0, 0, 0, Math.max(lastBottomSystemInset, lastBottomImeInset));
        }
    }

    private void navigateToTab(int destinationId) {
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == destinationId) {
            return;
        }
        androidx.navigation.NavOptions navOptions = new androidx.navigation.NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setRestoreState(true)
                .setPopUpTo(navController.getGraph().getStartDestinationId(), false, true)
                .build();
        navController.navigate(destinationId, null, navOptions);
    }
}