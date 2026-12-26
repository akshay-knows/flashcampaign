package com.flashcampaign.redemption.analytics.outbox.service;

import com.flashcampaign.redemption.analytics.outbox.entity.RedemptionAnalyticsOutbox;
import com.flashcampaign.redemption.analytics.outbox.enums.RedemptionAnalyticsOutboxStatus;
import com.flashcampaign.redemption.analytics.outbox.repository.RedemptionAnalyticsOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedemptionAnalyticsOutboxRelayService {

    private final RedemptionAnalyticsOutboxRepository repository;
    private final Clock clock;

    @Transactional
    public List<PendingAnalyticsMessage> claimBatch(int batchSize, long leaseSeconds) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<RedemptionAnalyticsOutbox> rows = repository.lockReadyBatch(now, batchSize);

        for (RedemptionAnalyticsOutbox row : rows) {
            row.setDeliveryStatus(RedemptionAnalyticsOutboxStatus.PROCESSING);
            row.setLockedUntil(now.plusSeconds(leaseSeconds));
            row.setAttemptCount(row.getAttemptCount() + 1);
        }
        repository.saveAll(rows);

        return rows.stream()
                .map(row -> new PendingAnalyticsMessage(
                        row.getId(), row.getEventId(), row.getPayload().toString()))
                .toList();
    }

    @Transactional
    public void markPublished(Long outboxId) {
        RedemptionAnalyticsOutbox row = repository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException("Outbox row not found: " + outboxId));
        row.setDeliveryStatus(RedemptionAnalyticsOutboxStatus.PUBLISHED);
        row.setPublishedAt(LocalDateTime.now(clock));
        row.setLockedUntil(null);
        row.setLastError(null);
    }

    @Transactional
    public void scheduleRetry(Long outboxId, String error, int maxAttempts, long initialRetrySeconds) {
        RedemptionAnalyticsOutbox row = repository.findById(outboxId)
                .orElseThrow(() -> new IllegalStateException("Outbox row not found: " + outboxId));
        row.setLockedUntil(null);
        row.setLastError(truncate(error));

        if (row.getAttemptCount() >= maxAttempts) {
            row.setDeliveryStatus(RedemptionAnalyticsOutboxStatus.FAILED);
            return;
        }

        int exponent = Math.min(Math.max(row.getAttemptCount() - 1, 0), 8);
        long delaySeconds = Math.min(initialRetrySeconds * (1L << exponent), 900L);
        row.setNextAttemptAt(LocalDateTime.now(clock).plusSeconds(delaySeconds));
        row.setDeliveryStatus(RedemptionAnalyticsOutboxStatus.PENDING);
    }

    private String truncate(String error) {
        if (error == null || error.isBlank()) {
            return "Unknown SQS publishing error";
        }
        return error.length() <= 1000 ? error : error.substring(0, 1000);
    }
}
