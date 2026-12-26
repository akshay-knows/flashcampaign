package com.flashcampaign.redemption.analytics.outbox.repository;

import com.flashcampaign.redemption.analytics.outbox.entity.RedemptionAnalyticsOutbox;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface RedemptionAnalyticsOutboxRepository
        extends JpaRepository<RedemptionAnalyticsOutbox, Long> {

    /**
     * Claim ready rows inside a transaction. SKIP LOCKED allows multiple service
     * instances to claim different rows; expired PROCESSING leases can be reclaimed.
     */
    @Query(value = """
            SELECT *
            FROM redemption_analytics_outbox
            WHERE (delivery_status = 'PENDING' AND next_attempt_at <= :now)
               OR (delivery_status = 'PROCESSING' AND locked_until IS NOT NULL AND locked_until <= :now)
            ORDER BY id
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<RedemptionAnalyticsOutbox> lockReadyBatch(
            @Param("now") LocalDateTime now,
            @Param("batchSize") int batchSize
    );
}
