package com.flashcampaign.analytics.lambda.model;

import java.math.BigDecimal;
import java.util.Map;

public record CampaignAnalyticsRow(
        String eventDate,
        Long campaignId,
        String campaignCode,
        String campaignName,
        String currency,
        long reservationsCreated,
        long confirmedOrders,
        long releasedBeforeConfirmation,
        long cancellationsAfterConfirmation,
        long expiredReservations,
        BigDecimal grossConfirmedDiscount,
        BigDecimal reversedDiscount,
        BigDecimal netDiscountAmount
) {
    public static CampaignAnalyticsRow from(Map<String, String> values) {
        return new CampaignAnalyticsRow(
                values.get("event_date"),
                parseLongNullable(values.get("campaign_id")),
                values.get("campaign_code"),
                values.get("campaign_name"),
                values.get("currency"),
                parseLong(values.get("reservations_created")),
                parseLong(values.get("confirmed_orders")),
                parseLong(values.get("released_before_confirmation")),
                parseLong(values.get("cancellations_after_confirmation")),
                parseLong(values.get("expired_reservations")),
                parseDecimal(values.get("gross_confirmed_discount")),
                parseDecimal(values.get("reversed_discount")),
                parseDecimal(values.get("net_discount_amount"))
        );
    }

    private static Long parseLongNullable(String value) {
        return value == null || value.isBlank() ? null : Long.valueOf(value);
    }

    private static long parseLong(String value) {
        return value == null || value.isBlank() ? 0L : Long.parseLong(value);
    }

    private static BigDecimal parseDecimal(String value) {
        return value == null || value.isBlank() ? BigDecimal.ZERO : new BigDecimal(value);
    }
}
