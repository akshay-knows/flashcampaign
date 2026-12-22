package com.flashcampaign.analytics.lambda.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class CampaignAnalyticsSqlBuilder {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private final String tableName;

    public CampaignAnalyticsSqlBuilder(String tableName) {
        if (tableName == null || !tableName.matches("[A-Za-z0-9_]+\\.[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException("ATHENA_TABLE must be database.table");
        }
        this.tableName = tableName;
    }

    public String campaignSummary(LocalDate startDate, LocalDate endDate, Long campaignId) {
        validateRange(startDate, endDate);
        return select(false, startDate, endDate, campaignId);
    }

    public String dailyCampaignSummary(LocalDate startDate, LocalDate endDate, Long campaignId) {
        validateRange(startDate, endDate);
        return select(true, startDate, endDate, campaignId);
    }

    private String select(boolean daily, LocalDate startDate, LocalDate endDate, Long campaignId) {
        String dateColumn = daily ? "event_date," : "CAST(NULL AS VARCHAR) AS event_date,";
        String campaignFilter = campaignId == null ? "" : " AND campaign_id = " + campaignId;

        return """
                SELECT
                    %s
                    campaign_id,
                    campaign_code,
                    campaign_name,
                    currency,
                    SUM(CASE WHEN event_type = 'REDEMPTION_RESERVED' THEN 1 ELSE 0 END) AS reservations_created,
                    SUM(CASE WHEN event_type = 'REDEMPTION_CONFIRMED' THEN 1 ELSE 0 END) AS confirmed_orders,
                    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'RESERVED' THEN 1 ELSE 0 END) AS released_before_confirmation,
                    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN 1 ELSE 0 END) AS cancellations_after_confirmation,
                    SUM(CASE WHEN event_type = 'REDEMPTION_EXPIRED' THEN 1 ELSE 0 END) AS expired_reservations,
                    SUM(CASE WHEN event_type = 'REDEMPTION_CONFIRMED' THEN discount_amount ELSE DECIMAL '0.0000' END) AS gross_confirmed_discount,
                    SUM(CASE WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN discount_amount ELSE DECIMAL '0.0000' END) AS reversed_discount,
                    SUM(CASE
                        WHEN event_type = 'REDEMPTION_CONFIRMED' THEN discount_amount
                        WHEN event_type = 'REDEMPTION_RELEASED' AND previous_status = 'CONFIRMED' THEN -discount_amount
                        ELSE DECIMAL '0.0000'
                    END) AS net_discount_amount
                FROM %s
                WHERE event_date BETWEEN '%s' AND '%s'%s
                GROUP BY %s campaign_id, campaign_code, campaign_name, currency
                ORDER BY net_discount_amount DESC
                """.formatted(
                dateColumn,
                tableName,
                DATE_FORMAT.format(startDate),
                DATE_FORMAT.format(endDate),
                campaignFilter,
                daily ? "event_date, " : ""
        );
    }

    private static void validateRange(LocalDate startDate, LocalDate endDate) {
        Objects.requireNonNull(startDate, "startDate is required");
        Objects.requireNonNull(endDate, "endDate is required");
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("endDate must be on or after startDate");
        }
        if (endDate.isAfter(startDate.plusDays(365))) {
            throw new IllegalArgumentException("Date range cannot exceed 366 days");
        }
    }
}
