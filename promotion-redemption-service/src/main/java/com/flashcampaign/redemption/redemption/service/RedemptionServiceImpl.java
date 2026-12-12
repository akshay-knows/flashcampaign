package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.CatalogServiceUnavailableException;
import com.flashcampaign.redemption.common.exception.IdempotencyConflictException;
import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.integration.catalog.client.PromotionCatalogClient;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedemptionServiceImpl implements RedemptionService {

    private final PromotionCatalogClient catalogClient;
    private final DiscountCalculationService discountCalculator;
    private final RedemptionRequestHasher requestHasher;
    private final RedemptionReservationTransactionService reservationTransactionService;
    private final RedemptionLifecycleTransactionService lifecycleService;
    private final RedemptionRepository redemptionRepository;
    private final RedemptionMapper mapper;
    private final Clock clock;

    @Override
    public RedemptionResponse reserveRedemption(
            CreateRedemptionRequest request, String idempotencyKey) {

        validateIdempotencyKey(idempotencyKey);
        String customerId = request.getCustomerId().trim();
        String normalizedKey = idempotencyKey.trim();
        String requestHash = requestHasher.generateHash(request);

        // Fast path for retries: avoid a Catalog HTTP call when we already have the result.
        var existing = redemptionRepository.findByCustomerIdAndIdempotencyKey(customerId, normalizedKey);
        if (existing.isPresent()) {
            return resolveRetry(existing.get(), requestHash);
        }

        PromotionDetailsResponse promotion = fetchPromotion(request.getPromoCode());
        validatePromotionAvailability(promotion, request.getPromoCode());

        BigDecimal discountAmount = discountCalculator.calculateDiscount(
                promotion, request.getCartAmount(), request.getCurrency());

        try {
            return reservationTransactionService.reserve(
                    request, normalizedKey, requestHash, promotion, discountAmount);
        } catch (DataIntegrityViolationException exception) {
            // Covers a simultaneous same-key request that won the unique database constraint.
            var concurrent = redemptionRepository.findByCustomerIdAndIdempotencyKey(customerId, normalizedKey);
            if (concurrent.isPresent()) {
                return resolveRetry(concurrent.get(), requestHash);
            }
            throw exception;
        }
    }

    @Override
    public RedemptionResponse getReservation(String reservationCode, String customerId) {
        if (!StringUtils.hasText(reservationCode) || !StringUtils.hasText(customerId)) {
            throw new IllegalArgumentException("Reservation code and customer ID are required.");
        }

        Redemption redemption = redemptionRepository
                .findByReservationCodeAndCustomerId(reservationCode.trim(), customerId.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found for the supplied customer."));

        return mapper.toResponse(redemption);
    }

    @Override
    public RedemptionResponse confirmRedemption(
            String reservationCode, ConfirmRedemptionRequest request) {
        log.info("Confirm redemption requested. reservationCode={}, orderReference={}",
                reservationCode, request.getOrderReference());
        return lifecycleService.confirm(reservationCode, request);
    }

    @Override
    public RedemptionResponse releaseRedemption(
            String reservationCode, ReleaseRedemptionRequest request) {
        log.info("Release redemption requested. reservationCode={}, reason={}",
                reservationCode, request.getReason());
        return lifecycleService.release(reservationCode, request);
    }

    private PromotionDetailsResponse fetchPromotion(String promoCode) {
        try {
            log.info("Fetching promotion from Catalog Service. promoCode={}", promoCode);
            return catalogClient.getPromotionDetails(promoCode.trim().toUpperCase(Locale.ROOT));
        } catch (FeignException.NotFound exception) {
            throw new ResourceNotFoundException("Promotion not found or unavailable: " + promoCode);
        } catch (FeignException exception) {
            log.error("Catalog Service request failed. promoCode={}, httpStatus={}",
                    promoCode, exception.status(), exception);
            throw new CatalogServiceUnavailableException(
                    "Unable to retrieve promotion details. Please retry later.", exception);
        }
    }

    private void validatePromotionAvailability(
            PromotionDetailsResponse promotion, String requestedPromoCode) {

        if (promotion == null
                || !StringUtils.hasText(promotion.getCampaignCode())
                || !StringUtils.hasText(promotion.getPromoCode())
                || promotion.getStatus() == null
                || promotion.getStartAt() == null
                || promotion.getEndAt() == null
                || promotion.getOfferVersionNumber() == null
                || promotion.getOfferType() == null
                || promotion.getDiscountValue() == null
                || !StringUtils.hasText(promotion.getCurrency())
                || promotion.getMinimumCartValue() == null) {
            throw new CatalogServiceUnavailableException(
                    "Catalog Service returned incomplete promotion details.", null);
        }

        if (!promotion.getPromoCode().equalsIgnoreCase(requestedPromoCode.trim())) {
            throw new PromotionEligibilityException(
                    "Catalog response does not match the requested promo code.");
        }

        if (!"ACTIVE".equals(promotion.getStatus().name())) {
            throw new PromotionEligibilityException("Promotion is not active.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (now.isBefore(promotion.getStartAt()) || now.isAfter(promotion.getEndAt())) {
            throw new PromotionEligibilityException(
                    "Promotion is outside its availability period.");
        }
    }

    private RedemptionResponse resolveRetry(Redemption existing, String requestHash) {
        if (!existing.getRequestHash().equals(requestHash)) {
            log.warn("Idempotency key reused with different request. customerId={}, reservationCode={}",
                    existing.getCustomerId(), existing.getReservationCode());
            throw new IdempotencyConflictException(
                    "The idempotency key has already been used with a different request.");
        }

        log.info("Idempotent reservation retry returned existing record. reservationCode={}, status={}",
                existing.getReservationCode(), existing.getStatus());
        return mapper.toResponse(existing);
    }

    private void validateIdempotencyKey(String idempotencyKey) {
        if (!StringUtils.hasText(idempotencyKey) || idempotencyKey.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "Idempotency-Key header is required and must not exceed 100 characters.");
        }
    }
}
