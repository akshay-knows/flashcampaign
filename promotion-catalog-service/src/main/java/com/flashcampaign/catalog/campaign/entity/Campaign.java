package com.flashcampaign.catalog.campaign.entity;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.common.entity.BaseEntity;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "campaigns",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_campaigns_campaign_code",
                        columnNames = "campaign_code"
                ),
                @UniqueConstraint(
                        name = "uk_campaigns_promo_code",
                        columnNames = "promo_code"
                )
        },
        indexes = {
                @Index(
                        name = "idx_campaigns_status_dates",
                        columnList = "campaign_status, start_at, end_at"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Campaign extends BaseEntity {

    @Column(
            name = "campaign_code",
            nullable = false,
            length = 50
    )
    private String campaignCode;

    @Column(
            name = "campaign_name",
            nullable = false,
            length = 150
    )
    private String campaignName;

    @Column(
            name = "promo_code",
            nullable = false,
            length = 50
    )
    private String promoCode;

    @Column(length = 500)
    private String description;

    @Column(
            name = "start_at",
            nullable = false,
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime startAt;

    @Column(
            name = "end_at",
            nullable = false,
            columnDefinition = "DATETIME(6)"
    )
    private LocalDateTime endAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "offer_version_id",
            nullable = false
    )
    private OfferVersion offerVersion;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "campaign_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private CampaignStatus status = CampaignStatus.DRAFT;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
