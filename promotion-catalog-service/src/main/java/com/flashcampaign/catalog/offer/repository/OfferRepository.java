package com.flashcampaign.catalog.offer.repository;

import com.flashcampaign.catalog.offer.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    Optional<Offer> findByOfferCode(String offerCode);

    boolean existsByOfferCode(String offerCode);


}
