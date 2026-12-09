package com.flashcampaign.catalog.offer.entity;

import com.flashcampaign.catalog.common.entity.BaseEntity;
import com.flashcampaign.catalog.offer.enums.OfferType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

@Entity
@Immutable
@Table(
        name = "offer_versions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_offer_versions_offer_version",
                        columnNames = {"offer_id", "version_number"}
                )
        }
)
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OfferVersion extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "offer_id",
            nullable = false,
            updatable = false
    )
    private Offer offer;

    @Column(
            name = "version_number",
            nullable = false,
            updatable = false
    )
    private Long versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "offer_type",
            nullable = false,
            length = 20,
            updatable = false
    )
    private OfferType offerType;

    @Column(
            name = "discount_value",
            nullable = false,
            precision = 19,
            scale = 4,
            updatable = false
    )
    private BigDecimal discountValue;

    @Column(
            name = "currency",
            nullable = false,
            length = 3,
            updatable = false
    )
    private String currency;

    @Column(
            name = "minimum_cart_value",
            nullable = false,
            precision = 19,
            scale = 4,
            updatable = false
    )
    private BigDecimal minimumCartValue;

    @Column(
            name = "maximum_discount_amount",
            precision = 19,
            scale = 4,
            updatable = false
    )
    private BigDecimal maximumDiscountAmount;
}
