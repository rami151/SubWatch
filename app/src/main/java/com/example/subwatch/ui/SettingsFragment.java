package com.example.subwatch.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.subwatch.R;
import com.example.subwatch.data.preference.SubWatchPreferences;
import com.example.subwatch.databinding.FragmentSettingsBinding;
import com.example.subwatch.worker.ReminderScheduler;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;

import java.util.Locale;

/**
 * Settings fragment displaying reminder preferences (F17, RG13, Figma 7:1318).
 * Modifying delay or time cancels and reschedules the WorkManager daily task.
 */
public class SettingsFragment extends Fragment {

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

        binding.cardDelaySelector.setOnClickListener(v -> showDelayPickerDialog());
        binding.cardTimeSelector.setOnClickListener(v -> showTimePickerDialog());
    }

    private void updateUi() {
        int delayDays = preferences.getReminderDelayDays();
        String delayText = getString(R.string.settings_delay_days, delayDays);
        binding.textDelayValue.setText(delayText);

        int hour = preferences.getReminderTimeHour();
        int minute = preferences.getReminderTimeMinute();
        String timeText = String.format(Locale.US, "%02d:%02d", hour, minute);
        binding.textTimeValue.setText(timeText);
    }

    private void showDelayPickerDialog() {
        // Options from 0 to 14 days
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
