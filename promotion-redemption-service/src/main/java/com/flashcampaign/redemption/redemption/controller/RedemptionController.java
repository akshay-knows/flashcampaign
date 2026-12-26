package com.flashcampaign.redemption.redemption.controller;

import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.service.RedemptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class RedemptionController {

    private final RedemptionService redemptionService;

    /*
     * Customer checkout endpoint.
     *
     * POST /api/v1/redemptions/reservations
     * Header: Idempotency-Key: checkout-attempt-1001
     *
     * Sample request:
     * {
     *   "customerId": "CUST-101",
     *   "promoCode": "SUMMER20",
     *   "cartReference": "CART-1001",
     *   "cartAmount": 2000.00,
     *   "currency": "INR"
     * }
     *
     * V1 accepts customerId in the request. V2 will derive it from JWT claims.
     */
    @PostMapping("/redemptions/reservations")
    public ResponseEntity<RedemptionResponse> reserve(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateRedemptionRequest request) {

        log.info("REST request to reserve promotion. customerId={}, promoCode={}, cartReference={}",
                request.getCustomerId(), request.getPromoCode(), request.getCartReference());

        RedemptionResponse response =
                redemptionService.reserveRedemption(request, idempotencyKey);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /*
     * GET /api/v1/redemptions/reservations/{reservationCode}?customerId=CUST-101
     */
    @GetMapping("/redemptions/reservations/{reservationCode}")
    public ResponseEntity<RedemptionResponse> getReservation(
            @PathVariable @NotBlank String reservationCode,
            @RequestParam @NotBlank String customerId) {

        return ResponseEntity.ok(
                redemptionService.getReservation(reservationCode, customerId));
    }

    /*
     * Internal Order Service callback.
     *
     * This mapping is intentionally not registered as a public API Gateway route.
     * Keep the Redemption Service on a private service network and allow only trusted
     * order-service callers until service-to-service authentication is implemented.
     */
    @PostMapping("/internal/redemptions/{reservationCode}/confirm")
    public ResponseEntity<RedemptionResponse> confirm(
            @PathVariable @NotBlank String reservationCode,
            @Valid @RequestBody ConfirmRedemptionRequest request) {

        return ResponseEntity.ok(
                redemptionService.confirmRedemption(reservationCode, request));
    }

    /*
     * Internal Order Service callback for payment failure or cancellation.
     * This endpoint is private-network only and is intentionally not exposed by the API Gateway.
     */
    @PostMapping("/internal/redemptions/{reservationCode}/release")
    public ResponseEntity<RedemptionResponse> release(
            @PathVariable @NotBlank String reservationCode,
            @Valid @RequestBody ReleaseRedemptionRequest request) {

        return ResponseEntity.ok(
                redemptionService.releaseRedemption(reservationCode, request));
    }
}
