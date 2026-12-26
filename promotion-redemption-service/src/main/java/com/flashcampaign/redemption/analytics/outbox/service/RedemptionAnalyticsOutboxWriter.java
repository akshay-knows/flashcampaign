package com.flashcampaign.redemption.analytics.outbox.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEvent;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.entity.RedemptionAnalyticsOutbox;
import com.flashcampaign.redemption.analytics.outbox.enums.RedemptionAnalyticsOutboxStatus;
import com.flashcampaign.redemption.analytics.outbox.repository.RedemptionAnalyticsOutboxRepository;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RedemptionAnalyticsOutboxWriter {

    private final RedemptionAnalyticsOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(
            Redemption redemption,
            RedemptionAnalyticsEventType eventType,
            LocalDateTime occurredAt,
            RedemptionStatus previousStatus
    ) {
        UUID eventId = UUID.randomUUID();
        RedemptionAnalyticsEvent event = new RedemptionAnalyticsEvent(
                eventId,
                eventType,
                1,
                occurredAt.toInstant(ZoneOffset.UTC),
                redemption.getReservationCode(),
                redemption.getCampaignId(),
                redemption.getCampaignCode(),
                redemption.getCampaignName(),
                redemption.getPromoCode(),
                redemption.getDiscountAmount(),
                redemption.getCurrency(),
                previousStatus == null ? null : previousStatus.name()
        );

        JsonNode payload = objectMapper.valueToTree(event);
        RedemptionAnalyticsOutbox outbox = RedemptionAnalyticsOutbox.builder()
                .eventId(eventId.toString())
                .eventType(eventType)
                .eventVersion(1)
                .reservationCode(redemption.getReservationCode())
                .payload(payload)
                .deliveryStatus(RedemptionAnalyticsOutboxStatus.PENDING)
                .attemptCount(0)
                .nextAttemptAt(LocalDateTime.now(clock))
                .build();

        outboxRepository.save(outbox);
    }
}
