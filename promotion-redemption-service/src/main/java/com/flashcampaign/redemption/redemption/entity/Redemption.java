package com.flashcampaign.redemption.redemption.entity;

import com.flashcampaign.redemption.common.entity.BaseEntity;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "redemptions",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_redemptions_reservation_code",
                        columnNames = "reservation_code"
                ),
                @UniqueConstraint(
                        name = "uk_redemptions_customer_idempotency",
                        columnNames = {"customer_id", "idempotency_key"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_redemptions_campaign_status",
                        columnList = "campaign_code, redemption_status"
                ),
                @Index(
                        name = "idx_redemptions_expiry",
                        columnList = "redemption_status, expires_at"
                ),
                @Index(
                        name = "idx_redemptions_customer_campaign",
                        columnList = "customer_id, campaign_code"
                ),
                @Index(
                        name = "idx_redemptions_order",
                        columnList = "order_reference"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Redemption extends BaseEntity {
    @Column(
            name = "reservation_code",
            nullable = false,
            length = 50
    )
    private String reservationCode;
    @Column(
            name = "idempotency_key",
            nullable = false,
            length = 100
    )
    private String idempotencyKey;
    @Column(
            name = "request_hash",
            nullable = false,
            length = 64
    )
    private String requestHash;
    @Column(
            name = "customer_id",
            nullable = false,
            length = 100
    )
    private String customerId;
    @Column(
            name = "campaign_code",
            nullable = false,
            length = 50
    )
    private String campaignCode;
    @Column(
            name = "promo_code",
            nullable = false,
            length = 50
    )
    private String promoCode;
    @Column(
            name = "cart_reference",
            nullable = false,
            length = 100
    )
    private String cartReference;
    @Column(
            name = "order_reference",
            length = 100
    )
    private String orderReference;
    @Column(
            name = "cart_amount",
            nullable = false,
            precision = 19,
            scale = 4
    )
    private BigDecimal cartAmount;
    @Column(
            name = "discount_amount",
            nullable = false,
            precision = 19,
            scale = 4
    )
    private BigDecimal discountAmount;
    @Column(
            name = "currency",
            nullable = false,
            length = 3
    )
    private String currency;
    @Column(
            name = "offer_version_number",
            nullable = false
    )
    private Long offerVersionNumber;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "offer_type",
            nullable = false,
            length = 20
    )
    private OfferType offerType;

    @Column(
            name = "discount_value",
            nullable = false,
            precision = 19,
            scale = 4
    )
    private BigDecimal discountValue;

    @Column(
            name = "minimum_cart_value",
            nullable = false,
            precision = 19,
            scale = 4
    )
    private BigDecimal minimumCartValue;

    @Column(
            name = "maximum_discount_amount",
            precision = 19,
            scale = 4
    )
    private BigDecimal maximumDiscountAmount;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "redemption_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private RedemptionStatus status = RedemptionStatus.RESERVED;

    @Column(
            name = "expires_at",
            nullable = false,
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime expiresAt;

    @Column(
            name = "confirmed_at",
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime confirmedAt;

    @Column(
            name = "released_at",
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime releasedAt;

    @Column(
            name = "expired_at",
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime expiredAt;

    @Column(
            name = "release_reason",
            length = 255
    )
    private String releaseReason;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
