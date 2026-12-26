package com.flashcampaign.redemption.analytics.outbox.service;

public record PendingAnalyticsMessage(Long outboxId, String eventId, String messageBody) {
}
