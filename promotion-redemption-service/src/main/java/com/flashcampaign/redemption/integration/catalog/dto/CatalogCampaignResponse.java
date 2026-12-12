package com.flashcampaign.redemption.integration.catalog.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class CatalogCampaignResponse {

    private String campaignCode;

    private CatalogCampaignStatus status;
}