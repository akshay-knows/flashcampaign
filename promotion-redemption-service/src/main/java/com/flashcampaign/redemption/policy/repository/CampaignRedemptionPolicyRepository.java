package com.flashcampaign.redemption.policy.repository;

import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CampaignRedemptionPolicyRepository
        extends JpaRepository<CampaignRedemptionPolicy, Long> {

    Optional<CampaignRedemptionPolicy> findByCampaignCode(
            String campaignCode
    );

    boolean existsByCampaignCode(String campaignCode);

    /*
     * Acquires an exclusive database lock on the policy row.
     *
     * Use inside a @Transactional reservation operation before
     * checking or modifying campaign redemption counters.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT policy
            FROM CampaignRedemptionPolicy policy
            WHERE policy.campaignCode = :campaignCode
            """)
    Optional<CampaignRedemptionPolicy> findByCampaignCodeForUpdate(
            @Param("campaignCode") String campaignCode
    );
}