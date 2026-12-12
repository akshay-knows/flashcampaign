package com.flashcampaign.redemption.policy.entity;


import com.flashcampaign.redemption.common.entity.BaseEntity;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
        name = "campaign_redemption_policies",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_redemption_policies_campaign",
                        columnNames = "campaign_code"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CampaignRedemptionPolicy extends BaseEntity {

    @Column(
            name = "campaign_code",
            nullable = false,
            length = 50
    )
    private String campaignCode;

    @Column(
            name = "max_redemptions",
            nullable = false
    )
    private Integer maxRedemptions;

    @Column(
            name = "max_per_customer",
            nullable = false
    )
    private Integer maxPerCustomer;

    @Column(
            name = "reserved_count",
            nullable = false
    )
    @Builder.Default
    private Integer reservedCount = 0;

    @Column(
            name = "confirmed_count",
            nullable = false
    )
    @Builder.Default
    private Integer confirmedCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(
            name = "policy_status",
            nullable = false,
            length = 20
    )
    @Builder.Default
    private PolicyStatus status = PolicyStatus.ACTIVE;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}