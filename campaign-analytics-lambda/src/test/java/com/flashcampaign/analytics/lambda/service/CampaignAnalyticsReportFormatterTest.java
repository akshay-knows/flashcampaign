package com.flashcampaign.analytics.lambda.service;

import com.flashcampaign.analytics.lambda.model.CampaignAnalyticsRow;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CampaignAnalyticsReportFormatterTest {

    @Test
    void formatsDailyCampaignCountsAndDiscountAmounts() {
        CampaignAnalyticsRow row = new CampaignAnalyticsRow(
                null, 101L, "DIWALI2027", "Diwali Mega Sale", "INR",
                100L, 80L, 10L, 2L, 8L,
                new BigDecimal("40000.00"), new BigDecimal("1000.00"), new BigDecimal("39000.00")
        );

        String report = new CampaignAnalyticsReportFormatter().format(
                LocalDate.parse("2026-12-21"), List.of(row));

        assertTrue(report.contains("Diwali Mega Sale [DIWALI2027]"));
        assertTrue(report.contains("Confirmed orders: 80"));
        assertTrue(report.contains("INR 39000.00"));
    }

    @Test
    void explainsWhenThereWasNoCampaignActivity() {
        String report = new CampaignAnalyticsReportFormatter().format(
                LocalDate.parse("2026-12-21"), List.of());
        assertTrue(report.contains("No campaign redemption events"));
    }
}
