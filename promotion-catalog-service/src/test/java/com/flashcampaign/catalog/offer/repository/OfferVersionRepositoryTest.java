package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class OfferVersionRepositoryTest {

    @Autowired
    private OfferVersionRepository offerVersionRepository;

    @Autowired
    private TestEntityManager entityManager;

    // -------------------------------------------------------------------------
    // FIND ALL VERSIONS FOR AN OFFER, ORDERED BY VERSION DESCENDING
    // -------------------------------------------------------------------------

    @Test
    void findAllByOfferIdOrderByVersionNumberDesc_shouldReturnVersionsInDescendingOrder() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("ORDERED");
        persistVersion(offer, 1L);
        persistVersion(offer, 3L);
        persistVersion(offer, 2L);

        // A version belonging to another offer must not appear in the result.
        Offer anotherOffer = persistOffer("OTHER");
        persistVersion(anotherOffer, 1L);

        // ACT
        List<OfferVersion> result =
                offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(offer.getId());

        // ASSERT
        assertThat(result)
                .extracting(OfferVersion::getVersionNumber)
                .containsExactly(3L, 2L, 1L);
    }

    @Test
    void findAllByOfferIdOrderByVersionNumberDesc_shouldReturnEmptyList_whenOfferHasNoVersions() {
        // TEST TYPE: EDGE-CASE REPOSITORY TEST
        // ARRANGE
        Offer offerWithoutVersions = persistOffer("NO-VERSIONS");

        // ACT
        List<OfferVersion> result =
                offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(
                        offerWithoutVersions.getId()
                );

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // FIND BY OFFER ID AND VERSION NUMBER
    // -------------------------------------------------------------------------

    @Test
    void findByOfferIdAndVersionNumber_shouldReturnVersion_whenItExists() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("FIND-VERSION");
        OfferVersion savedVersion = persistVersion(offer, 2L);

        // ACT
        var result = offerVersionRepository.findByOfferIdAndVersionNumber(
                offer.getId(),
                2L
        );

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedVersion.getId());
        assertThat(result.get().getVersionNumber()).isEqualTo(2L);
    }

    @Test
    void findByOfferIdAndVersionNumber_shouldReturnEmpty_whenVersionDoesNotExist() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("MISSING-VERSION");
        persistVersion(offer, 1L);

        // ACT
        var result = offerVersionRepository.findByOfferIdAndVersionNumber(
                offer.getId(),
                99L
        );

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // FIND LATEST VERSION
    // -------------------------------------------------------------------------

    @Test
    void findTopByOfferIdOrderByVersionNumberDesc_shouldReturnLatestVersion() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("LATEST");
        persistVersion(offer, 1L);
        persistVersion(offer, 4L);
        persistVersion(offer, 2L);

        // ACT
        var result = offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(
                offer.getId()
        );

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getVersionNumber()).isEqualTo(4L);
    }

    @Test
    void findTopByOfferIdOrderByVersionNumberDesc_shouldReturnEmpty_whenOfferHasNoVersions() {
        // TEST TYPE: EDGE-CASE REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("NO-LATEST");

        // ACT
        var result = offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(
                offer.getId()
        );

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // EXISTS BY OFFER ID AND VERSION NUMBER
    // -------------------------------------------------------------------------

    @Test
    void existsByOfferIdAndVersionNumber_shouldReturnTrueForExistingVersionAndFalseForMissingVersion() {
        // TEST TYPE: PRIMARY + NEGATIVE REPOSITORY TEST
        // ARRANGE
        Offer offer = persistOffer("EXISTS-VERSION");
        persistVersion(offer, 5L);

        // ACT
        boolean exists = offerVersionRepository.existsByOfferIdAndVersionNumber(
                offer.getId(),
                5L
        );
        boolean doesNotExist = offerVersionRepository.existsByOfferIdAndVersionNumber(
                offer.getId(),
                6L
        );

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
    }

    // -------------------------------------------------------------------------
    // TEST DATA HELPERS
    // -------------------------------------------------------------------------

    private Offer persistOffer(String suffix) {
        Offer offer = Offer.builder()
                .offerCode("OFFER-" + suffix)
                .offerName("Offer " + suffix)
                .description("Repository test offer")
                .status(OfferStatus.ACTIVE)
                .build();

        return entityManager.persistAndFlush(offer);
    }

    private OfferVersion persistVersion(Offer offer, Long versionNumber) {
        OfferVersion offerVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(versionNumber)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("15.0000"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("250.0000"))
                .maximumDiscountAmount(new BigDecimal("75.0000"))
                .build();

        return entityManager.persistAndFlush(offerVersion);
    }
}
