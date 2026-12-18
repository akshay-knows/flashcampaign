package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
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
    private OfferRepository offerRepository;

    // -------------------------------------------------------------------------
    // FIND ALL VERSIONS FOR AN OFFER, ORDERED BY VERSION DESCENDING
    // -------------------------------------------------------------------------

    @Test
    void findAllByOfferIdOrderByVersionNumberDesc_shouldReturnVersionsInDescendingOrder() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-ORDERED")
                .offerName("Offer for ordered versions")
                .status(OfferStatus.ACTIVE)
                .build());

        offerVersionRepository.saveAllAndFlush(List.of(
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(1L)
                        .offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("10.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("100.0000"))
                        .maximumDiscountAmount(new BigDecimal("50.0000"))
                        .build(),
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(3L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("200.0000"))
                        .maximumDiscountAmount(new BigDecimal("100.0000"))
                        .build(),
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(2L)
                        .offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("15.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("150.0000"))
                        .maximumDiscountAmount(new BigDecimal("75.0000"))
                        .build()
        ));

        Offer anotherOffer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-OTHER")
                .offerName("Another offer")
                .status(OfferStatus.ACTIVE)
                .build());

        offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(anotherOffer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("5.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("25.0000"))
                .build());

        // ACT
        List<OfferVersion> result =
                offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(offer.getId());

        // ASSERT
        assertThat(result)
                .extracting(OfferVersion::getVersionNumber)
                .containsExactly(3L, 2L, 1L);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findAllByOfferIdOrderByVersionNumberDesc_shouldReturnEmptyList_whenOfferHasNoVersions() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-NO-VERSIONS")
                .offerName("Offer without versions")
                .status(OfferStatus.ACTIVE)
                .build());

        // ACT
        List<OfferVersion> result =
                offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(offer.getId());

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // FIND BY OFFER ID AND VERSION NUMBER
    // -------------------------------------------------------------------------

    @Test
    void findByOfferIdAndVersionNumber_shouldReturnVersion_whenItExists() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-FIND-VERSION")
                .offerName("Offer for version lookup")
                .status(OfferStatus.ACTIVE)
                .build());

        OfferVersion savedVersion = offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20.0000"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500.0000"))
                .maximumDiscountAmount(new BigDecimal("200.0000"))
                .build());

        // ACT
        var result = offerVersionRepository.findByOfferIdAndVersionNumber(
                offer.getId(),
                2L
        );

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(savedVersion.getId());
        assertThat(result.get().getVersionNumber()).isEqualTo(2L);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findByOfferIdAndVersionNumber_shouldReturnEmpty_whenVersionDoesNotExist() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-MISSING-VERSION")
                .offerName("Offer for missing version test")
                .status(OfferStatus.ACTIVE)
                .build());

        offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("10.0000"))
                .currency("INR")
                .minimumCartValue(BigDecimal.ZERO)
                .maximumDiscountAmount(new BigDecimal("50.0000"))
                .build());

        // ACT
        var result = offerVersionRepository.findByOfferIdAndVersionNumber(
                offer.getId(),
                99L
        );

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // FIND LATEST VERSION
    // -------------------------------------------------------------------------

    @Test
    void findTopByOfferIdOrderByVersionNumberDesc_shouldReturnLatestVersion() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-LATEST")
                .offerName("Offer for latest version test")
                .status(OfferStatus.ACTIVE)
                .build());

        offerVersionRepository.saveAllAndFlush(List.of(
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(1L)
                        .offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("10.0000"))
                        .currency("INR")
                        .minimumCartValue(BigDecimal.ZERO)
                        .maximumDiscountAmount(new BigDecimal("50.0000"))
                        .build(),
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(4L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("200.0000"))
                        .maximumDiscountAmount(new BigDecimal("100.0000"))
                        .build(),
                OfferVersion.builder()
                        .offer(offer)
                        .versionNumber(2L)
                        .offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("15.0000"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("150.0000"))
                        .maximumDiscountAmount(new BigDecimal("75.0000"))
                        .build()
        ));

        // ACT
        var result =
                offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(offer.getId());

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getVersionNumber()).isEqualTo(4L);
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    @Test
    void findTopByOfferIdOrderByVersionNumberDesc_shouldReturnEmpty_whenOfferHasNoVersions() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-NO-LATEST")
                .offerName("Offer without a latest version")
                .status(OfferStatus.ACTIVE)
                .build());

        // ACT
        var result =
                offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(offer.getId());

        // ASSERT
        assertThat(result).isEmpty();
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}

    // -------------------------------------------------------------------------
    // EXISTS BY OFFER ID AND VERSION NUMBER
    // -------------------------------------------------------------------------

    @Test
    void existsByOfferIdAndVersionNumber_shouldReturnTrueForExistingVersionAndFalseForMissingVersion() {
        // ARRANGE
        Offer offer = offerRepository.saveAndFlush(Offer.builder()
                .offerCode("OFFER-EXISTS-VERSION")
                .offerName("Offer for version existence test")
                .status(OfferStatus.ACTIVE)
                .build());

        offerVersionRepository.saveAndFlush(OfferVersion.builder()
                .offer(offer)
                .versionNumber(5L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("15.0000"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("250.0000"))
                .maximumDiscountAmount(new BigDecimal("75.0000"))
                .build());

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
            // VERIFY
        // The persisted database results above verify the repository query behavior.
}
}
