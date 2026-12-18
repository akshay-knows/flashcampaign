package com.flashcampaign.catalog.campaign.repository;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.specification.CampaignSpecification;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import com.flashcampaign.catalog.offer.repository.OfferRepository;
import com.flashcampaign.catalog.offer.repository.OfferVersionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class CampaignRepositoryTest {

    @Autowired
    private CampaignRepository campaignRepository;

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private OfferVersionRepository offerVersionRepository;

    // -------------------------------------------------------------------------
    // FIND BY CAMPAIGN CODE
    // -------------------------------------------------------------------------

    @Test
    void findByCampaignCode_shouldReturnCampaign_whenCampaignExists() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-FIND-CODE")
                .offerName("Offer for campaign lookup")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("100.0000"))
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        Campaign campaign = campaignRepository.saveAndFlush(Campaign.builder()
                .campaignCode("CAM-FIND-CODE")
                .campaignName("Summer Sale")
                .promoCode("PROMO-FIND-CODE")
                .description("Campaign repository test")
                .startAt(LocalDateTime.of(2027, 6, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 6, 30, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build());

        // ACT
        var result = campaignRepository.findByCampaignCode("CAM-FIND-CODE");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(campaign.getId());
        assertThat(result.get().getCampaignName()).isEqualTo("Summer Sale");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findByCampaignCode_shouldReturnEmpty_whenCampaignDoesNotExist() {
        // ARRANGE
        String unknownCampaignCode = "CAM-UNKNOWN";

        // ACT
        var result = campaignRepository.findByCampaignCode(unknownCampaignCode);

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // FIND BY PROMO CODE
    // -------------------------------------------------------------------------

    @Test
    void findByPromoCode_shouldReturnCampaign_whenPromoCodeExists() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-FIND-PROMO")
                .offerName("Offer for promo lookup")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("15.0000"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("200.0000"))
                .maximumDiscountAmount(new BigDecimal("75.0000"))
                .build());

        Campaign campaign = campaignRepository.saveAndFlush(Campaign.builder()
                .campaignCode("CAM-FIND-PROMO")
                .campaignName("Winter Sale")
                .promoCode("PROMO-FIND-PROMO")
                .description("Campaign repository test")
                .startAt(LocalDateTime.of(2027, 12, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 12, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build());

        // ACT
        var result = campaignRepository.findByPromoCode("PROMO-FIND-PROMO");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(campaign.getId());
        assertThat(result.get().getCampaignCode()).isEqualTo("CAM-FIND-PROMO");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findByPromoCode_shouldReturnEmpty_whenPromoCodeDoesNotExist() {
        // ARRANGE
        String unknownPromoCode = "PROMO-UNKNOWN";

        // ACT
        var result = campaignRepository.findByPromoCode(unknownPromoCode);

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // EXISTS QUERIES
    // -------------------------------------------------------------------------

    @Test
    void existsByCampaignCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-EXISTS-CODE")
                .offerName("Offer for exists test")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAndFlush(Campaign.builder()
                .campaignCode("CAM-EXISTS-CODE")
                .campaignName("Exists Test")
                .promoCode("PROMO-EXISTS-CODE")
                .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 1, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build());

        // ACT
        boolean exists = campaignRepository.existsByCampaignCode("CAM-EXISTS-CODE");
        boolean doesNotExist = campaignRepository.existsByCampaignCode("CAM-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void existsByPromoCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-EXISTS-PROMO")
                .offerName("Offer for promo exists test")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAndFlush(Campaign.builder()
                .campaignCode("CAM-EXISTS-PROMO")
                .campaignName("Promo Exists Test")
                .promoCode("PROMO-EXISTS-PROMO")
                .startAt(LocalDateTime.of(2027, 2, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 2, 28, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build());

        // ACT
        boolean exists = campaignRepository.existsByPromoCode("PROMO-EXISTS-PROMO");
        boolean doesNotExist = campaignRepository.existsByPromoCode("PROMO-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void existsByPromoCodeAndCampaignCodeNot_shouldDetectAnotherCampaignButExcludeSameCampaign() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-PROMO-EXCLUSION")
                .offerName("Offer for promo exclusion test")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAndFlush(Campaign.builder()
                .campaignCode("CAM-PROMO-SELF")
                .campaignName("Promo Exclusion Test")
                .promoCode("PROMO-PROMO-SELF")
                .startAt(LocalDateTime.of(2027, 3, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 3, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build());

        // ACT
        boolean sameCampaignIsExcluded =
                campaignRepository.existsByPromoCodeAndCampaignCodeNot(
                        "PROMO-PROMO-SELF",
                        "CAM-PROMO-SELF"
                );
        boolean anotherCampaignHasThisPromoCode =
                campaignRepository.existsByPromoCodeAndCampaignCodeNot(
                        "PROMO-PROMO-SELF",
                        "CAM-DIFFERENT"
                );

        // ASSERT
        assertThat(sameCampaignIsExcluded).isFalse();
        assertThat(anotherCampaignHasThisPromoCode).isTrue();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // FIND BY STATUS WITH PAGINATION
    // -------------------------------------------------------------------------

    @Test
    void findByStatus_shouldReturnOnlyRequestedStatusAndRespectPagination() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-STATUS-PAGE")
                .offerName("Offer for status pagination")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-STATUS-ACTIVE-1")
                        .campaignName("Active One")
                        .promoCode("PROMO-STATUS-ACTIVE-1")
                        .startAt(LocalDateTime.of(2027, 4, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 4, 30, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-STATUS-ACTIVE-2")
                        .campaignName("Active Two")
                        .promoCode("PROMO-STATUS-ACTIVE-2")
                        .startAt(LocalDateTime.of(2027, 5, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 5, 31, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-STATUS-DRAFT")
                        .campaignName("Draft One")
                        .promoCode("PROMO-STATUS-DRAFT")
                        .startAt(LocalDateTime.of(2027, 6, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 6, 30, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.DRAFT)
                        .version(0L)
                        .build()
        ));

        // ACT
        Page<Campaign> result = campaignRepository.findByStatus(
                CampaignStatus.ACTIVE,
                PageRequest.of(0, 1, Sort.by("campaignCode").ascending())
        );

        // ASSERT
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getCampaignCode())
                .isEqualTo("CAM-STATUS-ACTIVE-1");
        assertThat(result.getTotalElements()).isEqualTo(2);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.getContent())
                .allMatch(campaign -> campaign.getStatus() == CampaignStatus.ACTIVE);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // FIND ACTIVE CAMPAIGNS WITHIN A TIME WINDOW
    // -------------------------------------------------------------------------

    @Test
    void findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual_shouldIncludeTimeBoundaries() {
        // ARRANGE
        LocalDateTime now = LocalDateTime.of(2027, 6, 15, 12, 0);

        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-ACTIVE-WINDOW")
                .offerName("Offer for active window")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-START-BOUNDARY")
                        .campaignName("Starts Now")
                        .promoCode("PROMO-WINDOW-START")
                        .startAt(now)
                        .endAt(now.plusHours(2))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-END-BOUNDARY")
                        .campaignName("Ends Now")
                        .promoCode("PROMO-WINDOW-END")
                        .startAt(now.minusHours(2))
                        .endAt(now)
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-CURRENT")
                        .campaignName("Currently Active")
                        .promoCode("PROMO-WINDOW-CURRENT")
                        .startAt(now.minusDays(1))
                        .endAt(now.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-EXPIRED")
                        .campaignName("Already Ended")
                        .promoCode("PROMO-WINDOW-EXPIRED")
                        .startAt(now.minusDays(2))
                        .endAt(now.minusSeconds(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-FUTURE")
                        .campaignName("Starts Later")
                        .promoCode("PROMO-WINDOW-FUTURE")
                        .startAt(now.plusSeconds(1))
                        .endAt(now.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-WINDOW-DRAFT")
                        .campaignName("Draft Campaign")
                        .promoCode("PROMO-WINDOW-DRAFT")
                        .startAt(now.minusDays(1))
                        .endAt(now.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.DRAFT)
                        .version(0L)
                        .build()
        ));

        // ACT
        Page<Campaign> result =
                campaignRepository.findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                        CampaignStatus.ACTIVE,
                        now,
                        now,
                        PageRequest.of(0, 10)
                );

        // ASSERT
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactlyInAnyOrder(
                        "CAM-WINDOW-START-BOUNDARY",
                        "CAM-WINDOW-END-BOUNDARY",
                        "CAM-WINDOW-CURRENT"
                );
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // SPECIFICATION: NULL FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldReturnAllCampaigns_whenFiltersAreNull() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-NULL")
                .offerName("Offer for null specification")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-ALL-1")
                        .campaignName("Summer One")
                        .promoCode("PROMO-SPEC-ALL-1")
                        .startAt(LocalDateTime.of(2027, 7, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 7, 31, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-ALL-2")
                        .campaignName("Winter One")
                        .promoCode("PROMO-SPEC-ALL-2")
                        .startAt(LocalDateTime.of(2027, 12, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 12, 31, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.DRAFT)
                        .version(0L)
                        .build()
        ));

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(null),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getTotalElements()).isEqualTo(2);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // SPECIFICATION: INDIVIDUAL FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldFilterByStatus() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-STATUS")
                .offerName("Offer for status filter")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-STATUS-ACTIVE")
                        .campaignName("Active Campaign")
                        .promoCode("PROMO-SPEC-STATUS-ACTIVE")
                        .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 1, 31, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-STATUS-DRAFT")
                        .campaignName("Draft Campaign")
                        .promoCode("PROMO-SPEC-STATUS-DRAFT")
                        .startAt(LocalDateTime.of(2027, 2, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 2, 28, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.DRAFT)
                        .version(0L)
                        .build()
        ));

        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setStatus(CampaignStatus.ACTIVE);

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(filters),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactly("CAM-SPEC-STATUS-ACTIVE");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findAllWithSpecification_shouldFilterCampaignNameCaseInsensitively() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-NAME")
                .offerName("Offer for name filter")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-NAME-MATCH")
                        .campaignName("Summer Clearance Event")
                        .promoCode("PROMO-SPEC-NAME-MATCH")
                        .startAt(LocalDateTime.of(2027, 3, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 3, 31, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-NAME-MISS")
                        .campaignName("Winter Clearance Event")
                        .promoCode("PROMO-SPEC-NAME-MISS")
                        .startAt(LocalDateTime.of(2027, 4, 1, 0, 0))
                        .endAt(LocalDateTime.of(2027, 4, 30, 23, 59))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build()
        ));

        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setCampaignName("  sUmMeR  ");

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(filters),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactly("CAM-SPEC-NAME-MATCH");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findAllWithSpecification_shouldFilterByStartDateFromInclusively() {
        // ARRANGE
        LocalDateTime boundary = LocalDateTime.of(2027, 5, 10, 0, 0);

        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-START")
                .offerName("Offer for start date filter")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-START-BEFORE")
                        .campaignName("Before Boundary")
                        .promoCode("PROMO-SPEC-START-BEFORE")
                        .startAt(boundary.minusDays(1))
                        .endAt(boundary.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-START-AT")
                        .campaignName("At Boundary")
                        .promoCode("PROMO-SPEC-START-AT")
                        .startAt(boundary)
                        .endAt(boundary.plusDays(2))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-START-AFTER")
                        .campaignName("After Boundary")
                        .promoCode("PROMO-SPEC-START-AFTER")
                        .startAt(boundary.plusDays(1))
                        .endAt(boundary.plusDays(3))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build()
        ));

        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setStartDateFrom(boundary);

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(filters),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactlyInAnyOrder("CAM-SPEC-START-AT", "CAM-SPEC-START-AFTER");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findAllWithSpecification_shouldFilterByEndDateUntilInclusively() {
        // ARRANGE
        LocalDateTime boundary = LocalDateTime.of(2027, 8, 20, 0, 0);

        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-END")
                .offerName("Offer for end date filter")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-END-BEFORE")
                        .campaignName("Ends Before")
                        .promoCode("PROMO-SPEC-END-BEFORE")
                        .startAt(boundary.minusDays(3))
                        .endAt(boundary.minusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-END-AT")
                        .campaignName("Ends At")
                        .promoCode("PROMO-SPEC-END-AT")
                        .startAt(boundary.minusDays(2))
                        .endAt(boundary)
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-END-AFTER")
                        .campaignName("Ends After")
                        .promoCode("PROMO-SPEC-END-AFTER")
                        .startAt(boundary.minusDays(1))
                        .endAt(boundary.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build()
        ));

        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setEndDateUntil(boundary);

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(filters),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactlyInAnyOrder("CAM-SPEC-END-BEFORE", "CAM-SPEC-END-AT");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // SPECIFICATION: COMBINED FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldCombineAllProvidedFiltersUsingAnd() {
        // ARRANGE
        LocalDateTime startBoundary = LocalDateTime.of(2027, 9, 1, 0, 0);
        LocalDateTime endBoundary = LocalDateTime.of(2027, 9, 30, 23, 59);

        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-SPEC-COMBINED")
                .offerName("Offer for combined filter")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        campaignRepository.saveAllAndFlush(List.of(
                Campaign.builder()
                        .campaignCode("CAM-SPEC-COMBINED-MATCH")
                        .campaignName("Summer Special")
                        .promoCode("PROMO-SPEC-COMBINED-MATCH")
                        .startAt(startBoundary.plusDays(1))
                        .endAt(endBoundary.minusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-COMBINED-STATUS")
                        .campaignName("Summer Special")
                        .promoCode("PROMO-SPEC-COMBINED-STATUS")
                        .startAt(startBoundary.plusDays(1))
                        .endAt(endBoundary.minusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.DRAFT)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-COMBINED-NAME")
                        .campaignName("Winter Special")
                        .promoCode("PROMO-SPEC-COMBINED-NAME")
                        .startAt(startBoundary.plusDays(1))
                        .endAt(endBoundary.minusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-COMBINED-START")
                        .campaignName("Summer Special")
                        .promoCode("PROMO-SPEC-COMBINED-START")
                        .startAt(startBoundary.minusDays(1))
                        .endAt(endBoundary.minusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build(),
                Campaign.builder()
                        .campaignCode("CAM-SPEC-COMBINED-END")
                        .campaignName("Summer Special")
                        .promoCode("PROMO-SPEC-COMBINED-END")
                        .startAt(startBoundary.plusDays(1))
                        .endAt(endBoundary.plusDays(1))
                        .offerVersion(offerVersion)
                        .status(CampaignStatus.ACTIVE)
                        .version(0L)
                        .build()
        ));

        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setStatus(CampaignStatus.ACTIVE);
        filters.setCampaignName("summer");
        filters.setStartDateFrom(startBoundary);
        filters.setEndDateUntil(endBoundary);

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(filters),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getContent())
                .extracting(Campaign::getCampaignCode)
                .containsExactly("CAM-SPEC-COMBINED-MATCH");
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}
}
