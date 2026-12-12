package com.flashcampaign.redemption.usage.repository;

import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerCampaignUsageRepository extends JpaRepository<CustomerCampaignUsage, Long> {

    Optional<CustomerCampaignUsage> findByCampaignCodeAndCustomerId(
            String campaignCode, String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT usage
            FROM CustomerCampaignUsage usage
            WHERE usage.campaignCode = :campaignCode
              AND usage.customerId = :customerId
            """)
    Optional<CustomerCampaignUsage> findByCampaignCodeAndCustomerIdForUpdate(
            @Param("campaignCode") String campaignCode,
            @Param("customerId") String customerId);

    /*
     * The campaign policy row must already be locked when this method is called.
     * That serializes first-time usage-row creation for this campaign.
     */
    @Modifying
    @Query(value = """
            INSERT INTO customer_campaign_usage
                (campaign_code, customer_id, reserved_count, confirmed_count,
                 created_at, updated_at, version)
            VALUES
                (:campaignCode, :customerId, 0, 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6), 0)
            ON DUPLICATE KEY UPDATE id = id
            """, nativeQuery = true)
    int createIfNotExists(
            @Param("campaignCode") String campaignCode,
            @Param("customerId") String customerId);

    @Query("""
            SELECT COALESCE(MAX(usage.reservedCount + usage.confirmedCount), 0)
            FROM CustomerCampaignUsage usage
            WHERE usage.campaignCode = :campaignCode
            """)
    Integer findMaximumUsageByCampaignCode(@Param("campaignCode") String campaignCode);
}
