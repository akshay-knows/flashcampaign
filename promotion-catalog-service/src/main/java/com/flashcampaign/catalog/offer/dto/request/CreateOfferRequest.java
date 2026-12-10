package com.flashcampaign.catalog.offer.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateOfferRequest {

    @NotBlank(message = "Offer code is required")
    @Size(max = 50, message = "Offer code cannot exceed 50 characters")
    private String offerCode;

    @NotBlank(message = "Offer name is required")
    @Size(max = 150, message = "Offer name cannot exceed 150 characters")
    private String offerName;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotNull(message = "Initial offer version is required")
    @Valid
    private OfferTermsRequest initialVersion;
}