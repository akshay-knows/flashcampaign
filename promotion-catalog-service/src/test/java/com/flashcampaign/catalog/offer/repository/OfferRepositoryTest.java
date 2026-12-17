package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class OfferRepositoryTest {

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private TestEntityManager entityManager;

    // -------------------------------------------------------------------------
    // FIND BY OFFER CODE
    // -------------------------------------------------------------------------

    @Test
    void findByOfferCode_shouldReturnOffer_whenOfferExists() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Offer savedOffer = persistOffer("FIND-CODE", OfferStatus.ACTIVE);

        // ACT
        var result = offerRepository.findByOfferCode("OFFER-FIND-CODE");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedOffer.getId());
        assertThat(result.get().getOfferName()).isEqualTo("Offer FIND-CODE");
        assertThat(result.get().getStatus()).isEqualTo(OfferStatus.ACTIVE);
    }

    @Test
    void findByOfferCode_shouldReturnEmpty_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        String unknownOfferCode = "OFFER-UNKNOWN";

        // ACT
        var result = offerRepository.findByOfferCode(unknownOfferCode);

        // ASSERT
        assertThat(result).isEmpty();
    }

    // -------------------------------------------------------------------------
    // EXISTS BY OFFER CODE
    // -------------------------------------------------------------------------

    @Test
    void existsByOfferCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // TEST TYPE: PRIMARY + NEGATIVE REPOSITORY TEST
        // ARRANGE
        persistOffer("EXISTS-CODE", OfferStatus.DRAFT);

        // ACT
        boolean exists = offerRepository.existsByOfferCode("OFFER-EXISTS-CODE");
        boolean doesNotExist = offerRepository.existsByOfferCode("OFFER-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
    }

    // -------------------------------------------------------------------------
    // TEST DATA HELPERS
    // -------------------------------------------------------------------------

    private Offer persistOffer(String suffix, OfferStatus status) {
        Offer offer = Offer.builder()
                .offerCode("OFFER-" + suffix)
                .offerName("Offer " + suffix)
                .description("Repository test offer")
                .status(status)
                .build();

        return entityManager.persistAndFlush(offer);
    }
}
