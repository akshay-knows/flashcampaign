package com.flashcampaign.catalog.campaign.repository;

import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface CampaignRepository extends
        JpaRepository<Campaign, Long>,
        JpaSpecificationExecutor<Campaign> {

    // Find campaign by unique campaign code
    Optional<Campaign> findByCampaignCode(String campaignCode);

    // Find campaign by unique promo code
    Optional<Campaign> findByPromoCode(String promoCode);

    // Check whether campaign code already exists
    boolean existsByCampaignCode(String campaignCode);

    // Check whether promo code already exists
    boolean existsByPromoCode(String promoCode);

    // Find campaigns by status
    Page<Campaign> findByStatus(CampaignStatus status, Pageable pageable);


    boolean existsByPromoCodeAndCampaignCodeNot(
            String promoCode,
            String campaignCode
    );


}