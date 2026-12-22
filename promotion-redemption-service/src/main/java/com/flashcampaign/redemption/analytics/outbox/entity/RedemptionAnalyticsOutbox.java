package com.flashcampaign.redemption.analytics.outbox.entity;

import com.fasterxml.jackson.databind.JsonNode;
import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.enums.RedemptionAnalyticsOutboxStatus;
import com.flashcampaign.redemption.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "redemption_analytics_outbox",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_analytics_outbox_event_id",
                columnNames = "event_id"
        ),
        indexes = {
                @Index(name = "idx_analytics_outbox_pending",
                        columnList = "delivery_status, next_attempt_at, id"),
                @Index(name = "idx_analytics_outbox_locked",
                        columnList = "delivery_status, locked_until")
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RedemptionAnalyticsOutbox extends BaseEntity {

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "event_id", nullable = false, length = 36)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 50)
    private RedemptionAnalyticsEventType eventType;

    @Column(name = "event_version", nullable = false)
    @Builder.Default
    private Integer eventVersion = 1;

    @Column(name = "reservation_code", nullable = false, length = 50)
    private String reservationCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "json")
    private JsonNode payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    @Builder.Default
    private RedemptionAnalyticsOutboxStatus deliveryStatus =
            RedemptionAnalyticsOutboxStatus.PENDING;

    @Column(name = "attempt_count", nullable = false)
    @Builder.Default
    private Integer attemptCount = 0;

    @Column(name = "next_attempt_at", nullable = false, columnDefinition = "DATETIME(6)")
    private LocalDateTime nextAttemptAt;

    @Column(name = "locked_until", columnDefinition = "DATETIME(6)")
    private LocalDateTime lockedUntil;

    @Column(name = "published_at", columnDefinition = "DATETIME(6)")
    private LocalDateTime publishedAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;
}
