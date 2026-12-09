package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.OfferVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfferVersionRepository extends JpaRepository<OfferVersion, Long> {

    Optional<OfferVersion> findByOffer_IdAndVersionNumber(
            Long offerId,
            Long versionNumber
    );

    Optional<OfferVersion> findTopByOffer_IdOrderByVersionNumberDesc(Long offerId);

    List<OfferVersion> findAllByOffer_IdOrderByVersionNumberDesc(Long offerId);
}
