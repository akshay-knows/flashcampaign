package com.flashcampaign.catalog.campaign.repository;

import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.LocalDateTime;
import java.util.Optional;

public interface CampaignRepository extends
        JpaRepository<Campaign, Long>,
        JpaSpecificationExecutor<Campaign> {

    Optional<Campaign> findByCampaignCode(String campaignCode);

    Optional<Campaign> findByPromoCode(String promoCode);

    boolean existsByCampaignCode(String campaignCode);

    boolean existsByPromoCode(String promoCode);

    boolean existsByPromoCodeAndCampaignCodeNot(
            String promoCode,
            String campaignCode
    );

    Page<Campaign> findByStatus(CampaignStatus status, Pageable pageable);

    Page<Campaign> findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
            CampaignStatus status,
            LocalDateTime nowForStart,
            LocalDateTime nowForEnd,
            Pageable pageable
    );
}
