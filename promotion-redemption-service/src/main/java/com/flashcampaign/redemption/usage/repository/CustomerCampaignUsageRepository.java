package com.flashcampaign.redemption.usage.repository;

import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerCampaignUsageRepository
        extends JpaRepository<CustomerCampaignUsage, Long> {

    Optional<CustomerCampaignUsage> findByCampaignCodeAndCustomerId(
            String campaignCode,
            String customerId
    );

    boolean existsByCampaignCodeAndCustomerId(
            String campaignCode,
            String customerId
    );

    /*
     * Locks an existing customer usage row before checking
     * or modifying per-customer redemption counters.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT usage
            FROM CustomerCampaignUsage usage
            WHERE usage.campaignCode = :campaignCode
              AND usage.customerId = :customerId
            """)
    Optional<CustomerCampaignUsage> findByCampaignCodeAndCustomerIdForUpdate(
            @Param("campaignCode") String campaignCode,
            @Param("customerId") String customerId
    );
    @Query("""
        SELECT COALESCE(
            MAX(usage.reservedCount + usage.confirmedCount),
            0
        )
        FROM CustomerCampaignUsage usage
        WHERE usage.campaignCode = :campaignCode
        """)
    Integer findMaximumUsageByCampaignCode(
            @Param("campaignCode") String campaignCode
    );
}