package com.flashcampaign.redemption.usage.entity;

import com.flashcampaign.redemption.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "customer_campaign_usage",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_customer_campaign_usage",
                        columnNames = {"campaign_code", "customer_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_customer_usage_customer",
                        columnList = "customer_id"
                )
        }
)
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CustomerCampaignUsage extends BaseEntity {

    @Column(
            name = "campaign_code",
            nullable = false,
            length = 50
    )
    private String campaignCode;

    @Column(
            name = "customer_id",
            nullable = false,
            length = 100
    )
    private String customerId;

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

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}