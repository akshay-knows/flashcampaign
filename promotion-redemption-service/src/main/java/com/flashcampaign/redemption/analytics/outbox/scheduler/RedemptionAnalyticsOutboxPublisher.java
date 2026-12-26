package com.flashcampaign.redemption.analytics.outbox.scheduler;

import com.flashcampaign.redemption.analytics.outbox.service.PendingAnalyticsMessage;
import com.flashcampaign.redemption.analytics.outbox.service.RedemptionAnalyticsOutboxRelayService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "analytics.outbox.publisher", name = "enabled", havingValue = "true")
public class RedemptionAnalyticsOutboxPublisher {

    private final SqsClient sqsClient;
    private final RedemptionAnalyticsOutboxRelayService relayService;

    @Value("${analytics.outbox.publisher.queue-url}")
    private String queueUrl;

    @Value("${analytics.outbox.publisher.batch-size:10}")
    private int batchSize;

    @Value("${analytics.outbox.publisher.lease-seconds:60}")
    private long leaseSeconds;

    @Value("${analytics.outbox.publisher.max-attempts:10}")
    private int maxAttempts;

    @Value("${analytics.outbox.publisher.initial-retry-seconds:5}")
    private long initialRetrySeconds;

    @Scheduled(fixedDelayString = "${analytics.outbox.publisher.fixed-delay-ms:5000}")
    public void publishPendingEvents() {
        if (queueUrl == null || queueUrl.isBlank()) {
            throw new IllegalStateException(
                    "analytics.outbox.publisher.queue-url is required when publisher is enabled");
        }

        int effectiveBatchSize = Math.max(1, Math.min(batchSize, 10));
        List<PendingAnalyticsMessage> messages =
                relayService.claimBatch(effectiveBatchSize, leaseSeconds);

        for (PendingAnalyticsMessage message : messages) {
            try {
                sqsClient.sendMessage(SendMessageRequest.builder()
                        .queueUrl(queueUrl)
                        .messageBody(message.messageBody())
                        .build());
                relayService.markPublished(message.outboxId());
                log.info("Analytics event sent to SQS. eventId={}, outboxId={}",
                        message.eventId(), message.outboxId());
            } catch (Exception exception) {
                log.error("Analytics event publishing failed. eventId={}, outboxId={}",
                        message.eventId(), message.outboxId(), exception);
                relayService.scheduleRetry(
                        message.outboxId(), exception.getMessage(), maxAttempts, initialRetrySeconds);
            }
        }
    }
}
