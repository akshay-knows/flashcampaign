
package com.flashcampaign.catalog.offer.controller;

import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.service.OfferService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin/offers")
public class OfferController {

    private final OfferService offerService;

    /*
     * Create a new Offer with its initial version.
     *
     * POST /api/v1/admin/offers
     *
     * Sample payload:
     * {
     *   "offerCode": "SUMMER2027",
     *   "offerName": "Summer Sale Offer",
     *   "description": "Summer promotional discount",
     *   "initialVersion": {
     *     "offerType": "PERCENTAGE",
     *     "discountValue": 15.00,
     *     "currency": "INR",
     *     "minimumCartValue": 500.00,
     *     "maximumDiscountAmount": 300.00
     *   }
     * }
     */
    @PostMapping
    public ResponseEntity<OfferResponse> createOffer(
            @Valid @RequestBody CreateOfferRequest request) {

        log.info("POST request received to create offer. Offer code: {}",
                request.getOfferCode());

        OfferResponse response = offerService.createOffer(request);

        log.info("Offer created successfully. Offer ID: {}, Offer code: {}",
                response.getId(), response.getOfferCode());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /*
     * Retrieve all offers.
     *
     * GET /api/v1/admin/offers
     */
    @GetMapping
    public ResponseEntity<List<OfferResponse>> getAllOffers() {

        log.info("REST request received to retrieve all offers");

        List<OfferResponse> response = offerService.getAllOffers();

        log.info("Successfully retrieved {} offers", response.size());

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve an offer using its database ID.
     *
     * GET /api/v1/admin/offers/{offerId}
     */
    @GetMapping("/{offerId}")
    public ResponseEntity<OfferResponse> getOfferById(
            @PathVariable @Positive Long offerId) {

        log.info("GET request received to retrieve offer. Offer ID: {}", offerId);

        OfferResponse response = offerService.getOfferById(offerId);

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve an offer using its unique business code.
     *
     * GET /api/v1/admin/offers/code/{offerCode}
     */
    @GetMapping("/code/{offerCode}")
    public ResponseEntity<OfferResponse> getOfferByCode(
            @PathVariable @NotBlank String offerCode) {

        log.info("GET request received to retrieve offer. Offer code: {}", offerCode);

        OfferResponse response = offerService.getOfferByCode(offerCode);

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve all versions of an offer.
     *
     * GET /api/v1/admin/offers/{offerId}/versions
     */
    @GetMapping("/{offerId}/versions")
    public ResponseEntity<List<OfferVersionResponse>> getOfferVersions(
            @PathVariable @Positive Long offerId) {

        log.info("GET request received to retrieve offer versions. Offer ID: {}",
                offerId);

        List<OfferVersionResponse> response =
                offerService.getOfferVersions(offerId);

        log.info("Retrieved {} versions for offer ID: {}",
                response.size(), offerId);

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve one specific immutable offer version.
     *
     * GET /api/v1/admin/offers/{offerId}/versions/{versionNumber}
     */
    @GetMapping("/{offerId}/versions/{versionNumber}")
    public ResponseEntity<OfferVersionResponse> getOfferVersion(
            @PathVariable @Positive Long offerId,
            @PathVariable @Positive Long versionNumber) {

        log.info("GET request received to retrieve offer version. Offer ID: {}, Version: {}",
                offerId, versionNumber);

        OfferVersionResponse response =
                offerService.getOfferVersion(offerId, versionNumber);

        return ResponseEntity.ok(response);
    }

    /*
     * Create a new immutable version of an existing offer.
     *
     * POST /api/v1/admin/offers/{offerId}/versions
     *
     * Sample payload:
     * {
     *   "offerType": "PERCENTAGE",
     *   "discountValue": 20.00,
     *   "currency": "INR",
     *   "minimumCartValue": 750.00,
     *   "maximumDiscountAmount": 400.00
     * }
     */
    @PostMapping("/{offerId}/versions")
    public ResponseEntity<OfferVersionResponse> createOfferVersion(
            @PathVariable @Positive Long offerId,
            @Valid @RequestBody OfferTermsRequest request) {

        log.info("POST request received to create a new offer version. Offer ID: {}",
                offerId);

        OfferVersionResponse response =
                offerService.createOfferVersion(offerId, request);

        log.info("Offer version created successfully. Offer ID: {}, Version: {}",
                offerId, response.getVersionNumber());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /*
     * Activate an offer.
     *
     * POST /api/v1/admin/offers/{offerId}/activate
     */
    @PostMapping("/{offerId}/activate")
    public ResponseEntity<OfferResponse> activateOffer(
            @PathVariable @Positive Long offerId) {

        log.info("POST request received to activate offer. Offer ID: {}", offerId);

        OfferResponse response = offerService.activateOffer(offerId);

        log.info("Offer activated successfully. Offer ID: {}", offerId);

        return ResponseEntity.ok(response);
    }

    /*
     * Deactivate an active offer.
     *
     * POST /api/v1/admin/offers/{offerId}/deactivate
     */
    @PostMapping("/{offerId}/deactivate")
    public ResponseEntity<OfferResponse> deactivateOffer(
            @PathVariable @Positive Long offerId) {

        log.info("POST request received to deactivate offer. Offer ID: {}", offerId);

        OfferResponse response = offerService.deactivateOffer(offerId);

        log.info("Offer deactivated successfully. Offer ID: {}", offerId);

        return ResponseEntity.ok(response);
    }
}
