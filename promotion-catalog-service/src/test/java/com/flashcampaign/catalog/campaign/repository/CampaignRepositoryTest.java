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
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Campaign savedCampaign = persistCampaign(
                "FIND-CODE",
                "Summer Sale",
                CampaignStatus.DRAFT,
                date(2027, 6, 1),
                date(2027, 6, 30)
        );

        // ACT
        var result = campaignRepository.findByCampaignCode("CAM-FIND-CODE");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedCampaign.getId());
        assertThat(result.get().getCampaignName()).isEqualTo("Summer Sale");
    }

    @Test
    void findByCampaignCode_shouldReturnEmpty_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        String unknownCampaignCode = "CAM-UNKNOWN";

        // ACT
        var result = campaignRepository.findByCampaignCode(unknownCampaignCode);

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // FIND BY PROMO CODE
    // -------------------------------------------------------------------------

    @Test
    void findByPromoCode_shouldReturnCampaign_whenPromoCodeExists() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Campaign savedCampaign = persistCampaign(
                "FIND-PROMO",
                "Winter Sale",
                CampaignStatus.ACTIVE,
                date(2027, 12, 1),
                date(2027, 12, 31)
        );

        // ACT
        var result = campaignRepository.findByPromoCode("PROMO-FIND-PROMO");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedCampaign.getId());
        assertThat(result.get().getCampaignCode()).isEqualTo("CAM-FIND-PROMO");
    }

    @Test
    void findByPromoCode_shouldReturnEmpty_whenPromoCodeDoesNotExist() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        String unknownPromoCode = "PROMO-UNKNOWN";

        // ACT
        var result = campaignRepository.findByPromoCode(unknownPromoCode);

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // EXISTS QUERIES
    // -------------------------------------------------------------------------

    @Test
    void existsByCampaignCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // TEST TYPE: PRIMARY + NEGATIVE REPOSITORY TEST
        // ARRANGE
        persistCampaign(
                "EXISTS-CODE",
                "Exists Test",
                CampaignStatus.DRAFT,
                date(2027, 1, 1),
                date(2027, 1, 31)
        );

        // ACT
        boolean exists = campaignRepository.existsByCampaignCode("CAM-EXISTS-CODE");
        boolean doesNotExist = campaignRepository.existsByCampaignCode("CAM-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
    }

    @Test
    void existsByPromoCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // TEST TYPE: PRIMARY + NEGATIVE REPOSITORY TEST
        // ARRANGE
        persistCampaign(
                "EXISTS-PROMO",
                "Promo Exists Test",
                CampaignStatus.DRAFT,
                date(2027, 2, 1),
                date(2027, 2, 28)
        );

        // ACT
        boolean exists = campaignRepository.existsByPromoCode("PROMO-EXISTS-PROMO");
        boolean doesNotExist = campaignRepository.existsByPromoCode("PROMO-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
    }

    @Test
    void existsByPromoCodeAndCampaignCodeNot_shouldExcludeTheSameCampaign() {
        // TEST TYPE: EDGE / BUSINESS-RULE REPOSITORY TEST
        // A campaign must not be considered a duplicate of its own promo code.
        // The database also has a unique constraint on promo_code, so creating
        // two different campaigns with the same promo code is intentionally
        // prevented at the persistence layer.
        // ARRANGE
        persistCampaign(
                "PROMO-SELF",
                "Self Exclusion Test",
                CampaignStatus.DRAFT,
                date(2027, 3, 1),
                date(2027, 3, 31)
        );

        // ACT
        boolean conflict = campaignRepository.existsByPromoCodeAndCampaignCodeNot(
                "PROMO-PROMO-SELF",
                "CAM-PROMO-SELF"
        );
        boolean unknownPromoConflict = campaignRepository.existsByPromoCodeAndCampaignCodeNot(
                "PROMO-DOES-NOT-EXIST",
                "CAM-PROMO-SELF"
        );

        // ASSERT
        assertThat(conflict).isFalse();
        assertThat(unknownPromoConflict).isFalse();
    }

    // -------------------------------------------------------------------------
    // FIND BY STATUS WITH PAGINATION
    // -------------------------------------------------------------------------

    @Test
    void findByStatus_shouldReturnOnlyRequestedStatusAndRespectPagination() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        persistCampaign("STATUS-ACTIVE-1", "Active One", CampaignStatus.ACTIVE,
                date(2027, 4, 1), date(2027, 4, 30));
        persistCampaign("STATUS-ACTIVE-2", "Active Two", CampaignStatus.ACTIVE,
                date(2027, 5, 1), date(2027, 5, 31));
        persistCampaign("STATUS-DRAFT", "Draft One", CampaignStatus.DRAFT,
                date(2027, 6, 1), date(2027, 6, 30));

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
    }

    // -------------------------------------------------------------------------
    // FIND ACTIVE CAMPAIGNS WITHIN A TIME WINDOW
    // -------------------------------------------------------------------------

    @Test
    void findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual_shouldIncludeTimeBoundaries() {
        // TEST TYPE: PRIMARY + EDGE-CASE REPOSITORY TEST
        // ARRANGE
        LocalDateTime now = LocalDateTime.of(2027, 6, 15, 12, 0);

        // Start boundary is inclusive: startAt == now.
        persistCampaign("WINDOW-START-BOUNDARY", "Starts Now", CampaignStatus.ACTIVE,
                now, now.plusHours(2));

        // End boundary is inclusive: endAt == now.
        persistCampaign("WINDOW-END-BOUNDARY", "Ends Now", CampaignStatus.ACTIVE,
                now.minusHours(2), now);

        persistCampaign("WINDOW-CURRENT", "Currently Active", CampaignStatus.ACTIVE,
                now.minusDays(1), now.plusDays(1));

        // Excluded: campaign already ended.
        persistCampaign("WINDOW-EXPIRED", "Already Ended", CampaignStatus.ACTIVE,
                now.minusDays(2), now.minusSeconds(1));

        // Excluded: campaign has not started.
        persistCampaign("WINDOW-FUTURE", "Starts Later", CampaignStatus.ACTIVE,
                now.plusSeconds(1), now.plusDays(1));

        // Excluded: status is not ACTIVE, even though dates contain now.
        persistCampaign("WINDOW-DRAFT", "Draft Campaign", CampaignStatus.DRAFT,
                now.minusDays(1), now.plusDays(1));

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
    }

    // -------------------------------------------------------------------------
    // SPECIFICATION EXECUTOR: NULL / EMPTY FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldReturnAllCampaigns_whenFiltersAreNull() {
        // TEST TYPE: EDGE-CASE REPOSITORY TEST
        // ARRANGE
        persistCampaign("SPEC-ALL-1", "Summer One", CampaignStatus.ACTIVE,
                date(2027, 7, 1), date(2027, 7, 31));
        persistCampaign("SPEC-ALL-2", "Winter One", CampaignStatus.DRAFT,
                date(2027, 12, 1), date(2027, 12, 31));

        // ACT
        Page<Campaign> result = campaignRepository.findAll(
                CampaignSpecification.withFilters(null),
                PageRequest.of(0, 10)
        );

        // ASSERT
        assertThat(result.getTotalElements()).isEqualTo(2);
    }

    // -------------------------------------------------------------------------
    // SPECIFICATION EXECUTOR: INDIVIDUAL FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldFilterByStatus() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        persistCampaign("SPEC-STATUS-ACTIVE", "Active Campaign", CampaignStatus.ACTIVE,
                date(2027, 1, 1), date(2027, 1, 31));
        persistCampaign("SPEC-STATUS-DRAFT", "Draft Campaign", CampaignStatus.DRAFT,
                date(2027, 2, 1), date(2027, 2, 28));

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
    }

    @Test
    void findAllWithSpecification_shouldFilterCampaignNameCaseInsensitively() {
        // TEST TYPE: PRIMARY + EDGE-CASE REPOSITORY TEST
        // ARRANGE
        persistCampaign("SPEC-NAME-MATCH", "Summer Clearance Event", CampaignStatus.ACTIVE,
                date(2027, 3, 1), date(2027, 3, 31));
        persistCampaign("SPEC-NAME-MISS", "Winter Clearance Event", CampaignStatus.ACTIVE,
                date(2027, 4, 1), date(2027, 4, 30));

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
    }

    @Test
    void findAllWithSpecification_shouldFilterByStartDateFromInclusively() {
        // TEST TYPE: PRIMARY + EDGE-CASE REPOSITORY TEST
        // ARRANGE
        LocalDateTime boundary = LocalDateTime.of(2027, 5, 10, 0, 0);
        persistCampaign("SPEC-START-BEFORE", "Before Boundary", CampaignStatus.ACTIVE,
                boundary.minusDays(1), boundary.plusDays(1));
        persistCampaign("SPEC-START-AT", "At Boundary", CampaignStatus.ACTIVE,
                boundary, boundary.plusDays(2));
        persistCampaign("SPEC-START-AFTER", "After Boundary", CampaignStatus.ACTIVE,
                boundary.plusDays(1), boundary.plusDays(3));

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
    }

    @Test
    void findAllWithSpecification_shouldFilterByEndDateUntilInclusively() {
        // TEST TYPE: PRIMARY + EDGE-CASE REPOSITORY TEST
        // ARRANGE
        LocalDateTime boundary = LocalDateTime.of(2027, 8, 20, 0, 0);
        persistCampaign("SPEC-END-BEFORE", "Ends Before", CampaignStatus.ACTIVE,
                boundary.minusDays(3), boundary.minusDays(1));
        persistCampaign("SPEC-END-AT", "Ends At", CampaignStatus.ACTIVE,
                boundary.minusDays(2), boundary);
        persistCampaign("SPEC-END-AFTER", "Ends After", CampaignStatus.ACTIVE,
                boundary.minusDays(1), boundary.plusDays(1));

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
    }

    // -------------------------------------------------------------------------
    // SPECIFICATION EXECUTOR: COMBINED FILTERS
    // -------------------------------------------------------------------------

    @Test
    void findAllWithSpecification_shouldCombineAllProvidedFiltersUsingAnd() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        LocalDateTime startBoundary = LocalDateTime.of(2027, 9, 1, 0, 0);
        LocalDateTime endBoundary = LocalDateTime.of(2027, 9, 30, 23, 59);

        persistCampaign("SPEC-COMBINED-MATCH", "Summer Special", CampaignStatus.ACTIVE,
                startBoundary.plusDays(1), endBoundary.minusDays(1));
        persistCampaign("SPEC-COMBINED-STATUS", "Summer Special", CampaignStatus.DRAFT,
                startBoundary.plusDays(1), endBoundary.minusDays(1));
        persistCampaign("SPEC-COMBINED-NAME", "Winter Special", CampaignStatus.ACTIVE,
                startBoundary.plusDays(1), endBoundary.minusDays(1));
        persistCampaign("SPEC-COMBINED-START", "Summer Special", CampaignStatus.ACTIVE,
                startBoundary.minusDays(1), endBoundary.minusDays(1));
        persistCampaign("SPEC-COMBINED-END", "Summer Special", CampaignStatus.ACTIVE,
                startBoundary.plusDays(1), endBoundary.plusDays(1));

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
    }

    // -------------------------------------------------------------------------
    // TEST DATA HELPERS
    // -------------------------------------------------------------------------

    private Campaign persistCampaign(
            String suffix,
            String campaignName,
            CampaignStatus status,
            LocalDateTime startAt,
            LocalDateTime endAt
    ) {
        Offer offer = offerRepository.saveAndFlush(
                Offer.builder()
                        .offerCode("OFFER-" + suffix)
                        .offerName("Offer for " + suffix)
                        .description("Repository test offer")
                        .status(OfferStatus.ACTIVE)
                        .build()
        );

        OfferVersion offerVersion = offerVersionRepository.saveAndFlush(
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(1L)
                        .offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("10.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("100.0000"))
                        .maximumDiscountAmount(new BigDecimal("50.0000"))
                        .build()
        );

        Campaign campaign = Campaign.builder()
                .campaignCode("CAM-" + suffix)
                .campaignName(campaignName)
                .promoCode("PROMO-" + suffix)
                .description("Repository test campaign")
                .startAt(startAt)
                .endAt(endAt)
                .offerVersion(offerVersion)
                .status(status)
                .version(0L)
                .build();

        return campaignRepository.saveAndFlush(campaign);
    }

    private static LocalDateTime date(int year, int month, int day) {
        return LocalDateTime.of(year, month, day, 0, 0);
    }
}
