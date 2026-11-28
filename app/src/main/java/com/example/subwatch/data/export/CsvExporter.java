package com.example.subwatch.data.export;

import androidx.annotation.NonNull;

import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Exports subscriptions to CSV format (F20, D7).
 */
public class CsvExporter {

    public static final String CSV_HEADER = "id,name,amount_minor,currency,billing_cycle,start_date,next_due_date,category,is_trial,trial_end_date,status,notes\n";

    public static String formatCsv(@NonNull List<SubscriptionWithCategory> items) {
        StringBuilder sb = new StringBuilder();
        sb.append(CSV_HEADER);
        for (SubscriptionWithCategory item : items) {
            Subscription sub = item.getSubscription();
            Category cat = item.getCategory();

            sb.append(sub.getId()).append(",");
            sb.append(escapeCsvField(sub.getName())).append(",");
            sb.append(sub.getAmountMinor()).append(",");
            sb.append(sub.getCurrency()).append(",");
            sb.append(sub.getBillingCycle().name()).append(",");
            sb.append(sub.getStartDate().toString()).append(",");
            sb.append(sub.getNextDueDate() != null ? sub.getNextDueDate().toString() : "").append(",");
            sb.append(escapeCsvField(cat != null ? cat.getName() : "")).append(",");
            sb.append(sub.isTrial()).append(",");
            sb.append(sub.getTrialEndDate() != null ? sub.getTrialEndDate().toString() : "").append(",");
            sb.append(sub.getStatus().name()).append(",");
            sb.append(escapeCsvField(sub.getNotes() != null ? sub.getNotes() : ""));
            sb.append("\n");
        }
        return sb.toString();
    }

    public static void exportToFile(@NonNull List<SubscriptionWithCategory> items, @NonNull File file) throws IOException {
        String csvContent = formatCsv(items);
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(csvContent);
            writer.flush();
        }
    }

    static String escapeCsvField(String field) {
        if (field == null) return "";
        boolean mustQuote = field.contains(",") || field.contains("\"") || field.contains("\n") || field.contains("\r");
        if (!mustQuote) {
            return field;
        }
        return "\"" + field.replace("\"", "\"\"") + "\"";
    }
}
