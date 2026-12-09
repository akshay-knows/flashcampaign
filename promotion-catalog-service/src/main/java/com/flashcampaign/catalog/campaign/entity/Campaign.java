
package com.flashcampaign.catalog.campaign.entity;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Builder
@AllArgsConstructor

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

    @Column(
            name = "max_entries",
            nullable = false
    )
    private Integer maxEntries;

    @Column(
            name = "max_entries_per_customer",
            nullable = false
    )
    private Integer maxEntriesPerCustomer;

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
