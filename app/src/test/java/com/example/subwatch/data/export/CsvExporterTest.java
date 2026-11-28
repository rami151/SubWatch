package com.example.subwatch.data.export;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.subwatch.data.entity.Category;
import com.example.subwatch.data.entity.Subscription;
import com.example.subwatch.data.model.SubscriptionWithCategory;
import com.example.subwatch.domain.BillingCycle;
import com.example.subwatch.domain.SubscriptionStatus;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;

public class CsvExporterTest {

    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void testFormatCsvWithEscapingAndHeader_F20_D7() throws IOException {
        Category cat = new Category("Vidéo, Streaming", 0xFF285644);
        Subscription sub = new Subscription.Builder()
                .id(42L)
                .name("Netflix \"Premium\", HD")
                .amountMinor(1999L)
                .currency("EUR")
                .billingCycle(BillingCycle.MONTHLY)
                .startDate(LocalDate.of(2025, 6, 1))
                .nextDueDate(LocalDate.of(2026, 12, 1))
                .status(SubscriptionStatus.ACTIVE)
                .notes("Line 1\nLine 2")
                .build();
        SubscriptionWithCategory item = new SubscriptionWithCategory(sub, cat);

        String csv = CsvExporter.formatCsv(List.of(item));

        assertTrue(csv.startsWith(CsvExporter.CSV_HEADER));
        assertTrue(csv.contains("42,\"Netflix \"\"Premium\"\", HD\",1999,EUR,MONTHLY,2025-06-01,2026-12-01,\"Vidéo, Streaming\",false,,ACTIVE,\"Line 1\nLine 2\""));

        File tempFile = temporaryFolder.newFile("test_export.csv");
        CsvExporter.exportToFile(List.of(item), tempFile);

        String fileContent = new String(Files.readAllBytes(tempFile.toPath()), java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(csv, fileContent);
    }
}
