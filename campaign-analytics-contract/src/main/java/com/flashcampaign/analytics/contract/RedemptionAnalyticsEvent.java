package com.flashcampaign.analytics.contract;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Versioned, PII-minimized event shared by the Redemption Service and analytics Lambdas.
 * Campaign ID/name can be null only for legacy rows created before snapshot fields existed.
 */
public record RedemptionAnalyticsEvent(
        UUID eventId,
        RedemptionAnalyticsEventType eventType,
        int eventVersion,
        Instant occurredAt,
        String reservationCode,
        Long campaignId,
        String campaignCode,
        String campaignName,
        String promoCode,
        BigDecimal discountAmount,
        String currency,
        String previousStatus
) {
    public RedemptionAnalyticsEvent {
        Objects.requireNonNull(eventId, "eventId is required");
        Objects.requireNonNull(eventType, "eventType is required");
        Objects.requireNonNull(occurredAt, "occurredAt is required");
        Objects.requireNonNull(reservationCode, "reservationCode is required");
        Objects.requireNonNull(campaignCode, "campaignCode is required");
        Objects.requireNonNull(promoCode, "promoCode is required");
        Objects.requireNonNull(discountAmount, "discountAmount is required");
        Objects.requireNonNull(currency, "currency is required");
        if (eventVersion < 1) {
            throw new IllegalArgumentException("eventVersion must be greater than zero");
        }
    }
}
