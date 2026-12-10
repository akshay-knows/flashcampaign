package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.OfferVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfferVersionRepository extends JpaRepository<OfferVersion, Long> {

    List<OfferVersion> findAllByOfferIdOrderByVersionNumberDesc(Long offerId);

    Optional<OfferVersion> findByOfferIdAndVersionNumber(
            Long offerId,
            Long versionNumber
    );

    Optional<OfferVersion> findTopByOfferIdOrderByVersionNumberDesc(Long offerId);

    boolean existsByOfferIdAndVersionNumber(Long offerId, Long versionNumber);
}