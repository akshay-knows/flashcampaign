package com.flashcampaign.catalog.offer.entity;

import com.flashcampaign.catalog.common.entity.BaseEntity;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "offers",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_offers_offer_code",
                        columnNames = "offer_code"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Offer extends BaseEntity {

    @Column(
            name = "offer_code",
            nullable = false,
            length = 50
    )
    private String offerCode;

    @Column(
            name = "offer_name",
            nullable = false,
            length = 150
    )
    private String offerName;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "offer_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private OfferStatus status = OfferStatus.DRAFT;
}
