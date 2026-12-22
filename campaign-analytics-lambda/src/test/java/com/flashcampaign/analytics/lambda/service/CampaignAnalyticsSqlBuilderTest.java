package com.flashcampaign.analytics.lambda.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CampaignAnalyticsSqlBuilderTest {

    private final CampaignAnalyticsSqlBuilder builder =
            new CampaignAnalyticsSqlBuilder("campaign_analytics.redemption_events");

    @Test
    void campaignSummaryFiltersByUtcEventDateAndReversesPostConfirmationDiscount() {
        String sql = builder.campaignSummary(
                LocalDate.parse("2026-12-21"),
                LocalDate.parse("2026-12-21"),
                101L
        );

        assertTrue(sql.contains("event_date BETWEEN '2026-12-21' AND '2026-12-21'"));
        assertTrue(sql.contains("campaign_id = 101"));
        assertTrue(sql.contains("event_type = 'REDEMPTION_CONFIRMED'"));
        assertTrue(sql.contains("previous_status = 'CONFIRMED'"));
        assertTrue(sql.contains("AS net_discount_amount"));
    }

    @Test
    void dailySummaryGroupsByPartitionDate() {
        String sql = builder.dailyCampaignSummary(
                LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-10"),
                null
        );

        assertTrue(sql.contains("SELECT\n    event_date,"));
        assertTrue(sql.contains("GROUP BY event_date, campaign_id"));
    }

    @Test
    void rejectsUnqualifiedOrInjectedTableNames() {
        assertThrows(IllegalArgumentException.class,
                () -> new CampaignAnalyticsSqlBuilder("redemption_events; DROP TABLE users"));
    }

    @Test
    void rejectsInvertedDateRange() {
        assertThrows(IllegalArgumentException.class,
                () -> builder.campaignSummary(
                        LocalDate.parse("2026-12-22"),
                        LocalDate.parse("2026-12-21"),
                        null
                ));
    }
}
