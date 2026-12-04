package com.example.subwatch.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.example.subwatch.BuildConfig;
import com.example.subwatch.R;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.data.repository.SubscriptionRepository;
import com.example.subwatch.data.util.DebugDataGenerator;
import com.example.subwatch.databinding.FragmentSettingsBinding;
import com.example.subwatch.worker.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.io.File;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.Locale;

/**
 * Settings fragment displaying reminder preferences, display options (currency, theme),
 * and CSV data export (F17, F20, RG12, RG13, D7, D8, Figma 7:1318, 9:2810).
 */
public class SettingsFragment extends Fragment {

    private static final List<String> CURRENCY_OPTIONS = FormulaireViewModel.COMMON_CURRENCIES;

    private FragmentSettingsBinding binding;
    private SubWatchPreferences preferences;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        preferences = new SubWatchPreferences(requireContext());

        updateUi();
        setupListeners();
    }

    private void setupListeners() {
        binding.cardDelaySelector.setOnClickListener(v -> showDelayPickerDialog());
        binding.cardTimeSelector.setOnClickListener(v -> showTimePickerDialog());
        binding.cardCurrencySelector.setOnClickListener(v -> showCurrencyPickerDialog());

        binding.groupTheme.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String mode;
            if (checkedId == R.id.buttonThemeLight) {
                mode = SubWatchPreferences.THEME_LIGHT;
            } else if (checkedId == R.id.buttonThemeDark) {
                mode = SubWatchPreferences.THEME_DARK;
            } else {
                mode = SubWatchPreferences.THEME_SYSTEM;
            }
            if (!mode.equals(preferences.getThemeMode())) {
                preferences.setThemeMode(mode);
                SubWatchPreferences.applyTheme(mode);
            }
        });

        binding.buttonExportCsv.setOnClickListener(v -> exportCsv());

        if (BuildConfig.DEBUG) {
            binding.dividerDebug.setVisibility(View.VISIBLE);
            binding.containerDebug.setVisibility(View.VISIBLE);
            binding.buttonDebugInsert15.setOnClickListener(v -> insertDebugData());
        } else {
            binding.dividerDebug.setVisibility(View.GONE);
            binding.containerDebug.setVisibility(View.GONE);
        }
    }

    private void insertDebugData() {
        binding.buttonDebugInsert15.setEnabled(false);
        SubscriptionRepository repository = SubscriptionRepository.getInstance(requireActivity().getApplication());

        repository.getSubscriptionCount(count -> {
            if (!isAdded() || binding == null) return;
            if (count == 0) {
                runDebugInsert(repository, false);
                return;
            }
            binding.buttonDebugInsert15.setEnabled(true);
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.settings_debug_replace_title)
                    .setMessage(getString(R.string.settings_debug_replace_message, count))
                    .setPositiveButton(R.string.settings_debug_replace_confirm, (d, w) -> runDebugInsert(repository, true))
                    .setNeutralButton(R.string.settings_debug_add_anyway, (d, w) -> runDebugInsert(repository, false))
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .show();
        });
    }

    private void runDebugInsert(@NonNull SubscriptionRepository repository, boolean replaceExisting) {
        if (!isAdded() || binding == null) return;
        binding.buttonDebugInsert15.setEnabled(false);
        Snackbar.make(binding.getRoot(), R.string.settings_debug_inserting, Snackbar.LENGTH_SHORT).show();

        List<Subscription> mockList = DebugDataGenerator.generate15Subscriptions(LocalDate.now());
        Runnable onDone = () -> {
            if (!isAdded() || binding == null) return;
            binding.buttonDebugInsert15.setEnabled(true);
            Snackbar.make(binding.getRoot(), R.string.settings_debug_success, Snackbar.LENGTH_SHORT).show();
        };

        if (replaceExisting) {
            repository.replaceAll(mockList, onDone);
        } else {
            repository.insertAll(mockList, onDone);
        }
    }

    private void updateUi() {
        // Reminders: Delay
        int delayDays = preferences.getReminderDelayDays();
        String delayText = getString(R.string.settings_delay_days, delayDays);
        binding.textDelayValue.setText(delayText);

        // Reminders: Time
        int hour = preferences.getReminderTimeHour();
        int minute = preferences.getReminderTimeMinute();
        String timeText = String.format(Locale.US, "%02d:%02d", hour, minute);
        binding.textTimeValue.setText(timeText);

        // Display: Currency
        String curr = preferences.getDefaultCurrency();
        String symbol;
        try {
            symbol = Currency.getInstance(curr).getSymbol(Locale.FRANCE);
        } catch (Exception e) {
            symbol = curr;
        }
        binding.textCurrencyValue.setText(curr + " (" + symbol + ")");

        // Display: Theme
        String theme = preferences.getThemeMode();
        if (SubWatchPreferences.THEME_LIGHT.equals(theme)) {
            binding.groupTheme.check(R.id.buttonThemeLight);
        } else if (SubWatchPreferences.THEME_DARK.equals(theme)) {
            binding.groupTheme.check(R.id.buttonThemeDark);
        } else {
            binding.groupTheme.check(R.id.buttonThemeSystem);
        }
    }

    private void showDelayPickerDialog() {
        final String[] delayOptions = new String[15];
        delayOptions[0] = getString(R.string.settings_delay_zero);
        delayOptions[1] = getString(R.string.settings_delay_one);
        for (int i = 2; i <= 14; i++) {
            delayOptions[i] = getString(R.string.settings_delay_days_format, i);
        }

        int currentDelay = preferences.getReminderDelayDays();
        if (currentDelay < 0 || currentDelay > 14) {
            currentDelay = SubWatchPreferences.DEFAULT_DELAY_DAYS;
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_dialog_delay_title)
                .setSingleChoiceItems(delayOptions, currentDelay, (dialog, which) -> {
                    preferences.setReminderDelayDays(which);
                    // RG13: cancel and reschedule WorkManager task
                    ReminderScheduler.reschedule(requireContext());
                    updateUi();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void showTimePickerDialog() {
        int currentHour = preferences.getReminderTimeHour();
        int currentMinute = preferences.getReminderTimeMinute();

        MaterialTimePicker picker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(currentHour)
                .setMinute(currentMinute)
                .setTitleText(R.string.settings_time_label)
                .build();

        picker.addOnPositiveButtonClickListener(v -> {
            preferences.setReminderTime(picker.getHour(), picker.getMinute());
            // RG13: cancel and reschedule WorkManager task
            ReminderScheduler.reschedule(requireContext());
            updateUi();
        });

        picker.show(getParentFragmentManager(), "reminder_time_picker");
    }

    private void showCurrencyPickerDialog() {
        String[] items = new String[CURRENCY_OPTIONS.size()];
        int selectedIndex = 0;
        String currentCurrency = preferences.getDefaultCurrency();

        for (int i = 0; i < CURRENCY_OPTIONS.size(); i++) {
            String code = CURRENCY_OPTIONS.get(i);
            String symbol;
            try {
                symbol = Currency.getInstance(code).getSymbol(Locale.FRANCE);
            } catch (Exception e) {
                symbol = code;
            }
            items[i] = code + " (" + symbol + ")";
            if (code.equalsIgnoreCase(currentCurrency)) {
                selectedIndex = i;
            }
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.settings_dialog_currency_title)
                .setSingleChoiceItems(items, selectedIndex, (dialog, which) -> {
                    String selectedCode = CURRENCY_OPTIONS.get(which);
                    preferences.setDefaultCurrency(selectedCode);
                    updateUi();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.dialog_cancel, null)
                .show();
    }

    private void exportCsv() {
        File exportFile = new File(requireContext().getFilesDir(), "abonnements.csv");
        SubscriptionRepository repository = SubscriptionRepository.getInstance(requireActivity().getApplication());

        repository.exportAllToCsv(exportFile, success -> {
            if (!isAdded() || !success) return;

            Uri uri = FileProvider.getUriForFile(
                    requireContext(),
                    requireContext().getPackageName() + ".fileprovider",
                    exportFile
            );

            // Open share sheet (D7)
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/csv");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(shareIntent, getString(R.string.export_share_title)));

            // Confirmation notification matching Figma 9:2886
            Snackbar.make(binding.getRoot(),
                    getString(R.string.export_success, "abonnements.csv"),
                    Snackbar.LENGTH_LONG)
                    .setAction(R.string.btn_ok, v -> {})
                    .show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
