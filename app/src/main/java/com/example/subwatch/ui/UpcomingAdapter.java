package com.example.subwatch.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.subwatch.R;
import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.databinding.ItemUpcomingSubscriptionBinding;
import com.example.subwatch.domain.AmountFormatter;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Adapter for the upcoming subscriptions list on the Dashboard (F14, Figma 5:54).
 */
public class UpcomingAdapter extends ListAdapter<SubscriptionWithCategory, UpcomingAdapter.ViewHolder> {

    private final Clock clock;
    private final Consumer<SubscriptionWithCategory> onItemClick;

    public UpcomingAdapter(Clock clock, Consumer<SubscriptionWithCategory> onItemClick) {
        super(DIFF_CALLBACK);
        this.clock = clock;
        this.onItemClick = onItemClick;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemUpcomingSubscriptionBinding binding = ItemUpcomingSubscriptionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false
        );
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemUpcomingSubscriptionBinding binding;

        ViewHolder(ItemUpcomingSubscriptionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(SubscriptionWithCategory item) {
            Context context = itemView.getContext();
            Subscription sub = item.getSubscription();
            Category cat = item.getCategory();

            // Date block (day + short month)
            LocalDate nextDue = sub.getNextDueDate();
            binding.textDateDay.setText(String.valueOf(nextDue.getDayOfMonth()));
            String monthName = nextDue.getMonth().getDisplayName(TextStyle.SHORT, Locale.FRANCE);
            binding.textDateMonth.setText(monthName);

            // Category initial circle
            String catName = (cat != null && cat.getName() != null && !cat.getName().trim().isEmpty())
                    ? cat.getName()
                    : context.getString(R.string.category_uncategorized);
            int catColor = cat != null ? cat.getColor() : 0xFF5C675F;
            String initial = catName.substring(0, 1).toUpperCase(Locale.FRANCE);
            binding.textCategoryInitial.setText(initial);
            if (binding.textCategoryInitial.getBackground() instanceof GradientDrawable) {
                ((GradientDrawable) binding.textCategoryInitial.getBackground().mutate()).setColor(catColor);
            }

            // Subscription name
            binding.textSubscriptionName.setText(sub.getName());

            // Relative date subtitle
            LocalDate today = LocalDate.now(clock);
            long days = ChronoUnit.DAYS.between(today, nextDue);
            boolean isTrial = sub.isTrial();
            String relativeText;
            if (isTrial) {
                if (days <= 0) {
                    relativeText = context.getString(R.string.trial_end_today);
                } else if (days == 1) {
                    relativeText = context.getString(R.string.trial_end_tomorrow);
                } else {
                    relativeText = context.getString(R.string.trial_end_in_days, (int) days);
                }
            } else {
                if (days <= 0) {
                    relativeText = context.getString(R.string.due_today);
                } else if (days == 1) {
                    relativeText = context.getString(R.string.due_tomorrow);
                } else {
                    relativeText = context.getString(R.string.due_in_days, (int) days);
                }
            }
            binding.textDueSubtitle.setText(relativeText);

            // Amount
            binding.textAmount.setText(AmountFormatter.formatForDisplay(sub.getAmountMinor(), sub.getCurrency()));
            binding.textAfterTrial.setVisibility(isTrial ? View.VISIBLE : View.GONE);

            // Item click
            itemView.setOnClickListener(v -> {
                if (onItemClick != null) {
                    onItemClick.accept(item);
                }
            });
        }
    }

    private static final DiffUtil.ItemCallback<SubscriptionWithCategory> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<SubscriptionWithCategory>() {
                @Override
                public boolean areItemsTheSame(@NonNull SubscriptionWithCategory oldItem,
                                               @NonNull SubscriptionWithCategory newItem) {
                    return oldItem.getSubscription().getId() == newItem.getSubscription().getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull SubscriptionWithCategory oldItem,
                                                  @NonNull SubscriptionWithCategory newItem) {
                    return oldItem.getSubscription().equals(newItem.getSubscription());
                }
            };
}
