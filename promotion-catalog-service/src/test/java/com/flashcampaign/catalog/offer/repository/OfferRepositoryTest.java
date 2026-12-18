package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class OfferRepositoryTest {

    @Autowired
    private OfferRepository offerRepository;

    // -------------------------------------------------------------------------
    // FIND BY OFFER CODE
    // -------------------------------------------------------------------------

    @Test
    void findByOfferCode_shouldReturnOffer_whenOfferExists() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-FIND-CODE")
                .offerName("Summer Discount")
                .description("Summer discount offer")
                .status(OfferStatus.ACTIVE)
                .build());

        // ACT
        var result = offerRepository.findByOfferCode("OFFER-FIND-CODE");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(offer.getId());
        assertThat(result.get().getOfferName()).isEqualTo("Summer Discount");
        assertThat(result.get().getStatus()).isEqualTo(OfferStatus.ACTIVE);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findByOfferCode_shouldReturnEmpty_whenOfferDoesNotExist() {
        // ARRANGE
        String unknownOfferCode = "OFFER-UNKNOWN";

        // ACT
        var result = offerRepository.findByOfferCode(unknownOfferCode);

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // EXISTS BY OFFER CODE
    // -------------------------------------------------------------------------

    @Test
    void existsByOfferCode_shouldReturnTrueForExistingCodeAndFalseForUnknownCode() {
        // ARRANGE
        offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-EXISTS-CODE")
                .offerName("Offer for exists test")
                .description("Repository test offer")
                .status(OfferStatus.DRAFT)
                .build());

        // ACT
        boolean exists = offerRepository.existsByOfferCode("OFFER-EXISTS-CODE");
        boolean doesNotExist = offerRepository.existsByOfferCode("OFFER-MISSING");

        // ASSERT
        assertThat(exists).isTrue();
        assertThat(doesNotExist).isFalse();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}
}
