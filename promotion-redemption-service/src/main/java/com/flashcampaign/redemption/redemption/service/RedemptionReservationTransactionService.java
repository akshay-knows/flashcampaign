package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.service.RedemptionAnalyticsOutboxWriter;
import com.flashcampaign.redemption.common.exception.IdempotencyConflictException;
import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.common.exception.RedemptionConflictException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedemptionReservationTransactionService {

    private final CampaignRedemptionPolicyRepository policyRepository;
    private final CustomerCampaignUsageRepository usageRepository;
    private final RedemptionRepository redemptionRepository;
    private final RedemptionMapper mapper;
    private final RedemptionAnalyticsOutboxWriter analyticsOutboxWriter;
    private final Clock clock;

    @Value("${redemption.reservation-ttl:PT10M}")
    private Duration reservationTtl;

    /*
     * This method is deliberately a separate Spring bean from the facade.
     * The Catalog HTTP call and discount calculation happen before this transaction.
     */
    @Transactional
    public RedemptionResponse reserve(
            CreateRedemptionRequest request,
            String idempotencyKey,
            String requestHash,
            PromotionDetailsResponse promotion,
            BigDecimal discountAmount) {

        String customerId = request.getCustomerId().trim();
        String campaignCode = promotion.getCampaignCode().trim().toUpperCase(Locale.ROOT);

        // Recheck idempotency after entering the transaction to handle simultaneous retries.
        var existing = redemptionRepository.findByCustomerIdAndIdempotencyKey(customerId, idempotencyKey);
        if (existing.isPresent()) {
            return resolveIdempotentRetry(existing.get(), requestHash);
        }

        // Lock order is always: campaign policy -> customer usage -> redemption.
        CampaignRedemptionPolicy policy = policyRepository.findByCampaignCodeForUpdate(campaignCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No redemption policy is configured for campaign: " + campaignCode));

        if (policy.getStatus() != PolicyStatus.ACTIVE) {
            throw new RedemptionConflictException(
                    "New redemptions are disabled for campaign: " + campaignCode);
        }

        int totalAllocated = policy.getReservedCount() + policy.getConfirmedCount();
        if (totalAllocated >= policy.getMaxRedemptions()) {
            throw new PromotionEligibilityException(
                    "This campaign has reached its total redemption limit.");
        }

        // The policy lock serializes first-time usage-row creation for this campaign.
        usageRepository.createIfNotExists(campaignCode, customerId);
        CustomerCampaignUsage usage = usageRepository
                .findByCampaignCodeAndCustomerIdForUpdate(campaignCode, customerId)
                .orElseThrow(() -> new IllegalStateException(
                        "Unable to initialize customer campaign usage."));

        int customerAllocated = usage.getReservedCount() + usage.getConfirmedCount();
        if (customerAllocated >= policy.getMaxPerCustomer()) {
            throw new PromotionEligibilityException(
                    "You have reached the redemption limit for this campaign.");
        }

        if (reservationTtl == null || reservationTtl.isZero() || reservationTtl.isNegative()) {
            throw new IllegalStateException("Reservation TTL must be a positive duration.");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime expiresAt = now.plus(reservationTtl);

        // A reservation must never outlive the campaign.
        if (promotion.getEndAt().isBefore(expiresAt)) {
            expiresAt = promotion.getEndAt();
        }
        if (!expiresAt.isAfter(now)) {
            throw new PromotionEligibilityException(
                    "The campaign is no longer available for reservation.");
        }

        policy.setReservedCount(policy.getReservedCount() + 1);
        usage.setReservedCount(usage.getReservedCount() + 1);
        policyRepository.save(policy);
        usageRepository.save(usage);

        Redemption redemption = Redemption.builder()
                .reservationCode(generateReservationCode())
                .idempotencyKey(idempotencyKey)
                .requestHash(requestHash)
                .customerId(customerId)
                .campaignCode(campaignCode)
                .campaignId(promotion.getCampaignId())
                .campaignName(promotion.getCampaignName())
                .promoCode(request.getPromoCode().trim().toUpperCase(Locale.ROOT))
                .cartReference(request.getCartReference().trim())
                .cartAmount(request.getCartAmount())
                .discountAmount(discountAmount)
                .currency(request.getCurrency().trim().toUpperCase(Locale.ROOT))
                .offerVersionNumber(promotion.getOfferVersionNumber())
                .offerType(promotion.getOfferType())
                .discountValue(promotion.getDiscountValue())
                .minimumCartValue(promotion.getMinimumCartValue())
                .maximumDiscountAmount(promotion.getMaximumDiscountAmount())
                .status(RedemptionStatus.RESERVED)
                .expiresAt(expiresAt)
                .build();

        // Flush inside the transaction so a persistence error rolls the counters back too.
        Redemption saved = redemptionRepository.saveAndFlush(redemption);
        analyticsOutboxWriter.append(
                saved, RedemptionAnalyticsEventType.REDEMPTION_RESERVED, now, null);

        log.info("Redemption reserved. reservationCode={}, campaignCode={}, customerId={}, discountAmount={}, expiresAt={}",
                saved.getReservationCode(), campaignCode, customerId, discountAmount, expiresAt);

        return mapper.toResponse(saved);
    }

    private RedemptionResponse resolveIdempotentRetry(Redemption existing, String requestHash) {
        if (!existing.getRequestHash().equals(requestHash)) {
            log.warn("Idempotency key reused with a different request. customerId={}, reservationCode={}",
                    existing.getCustomerId(), existing.getReservationCode());
            throw new IdempotencyConflictException(
                    "The idempotency key has already been used with a different request.");
        }

        log.info("Returning original reservation for idempotent retry. reservationCode={}, status={}",
                existing.getReservationCode(), existing.getStatus());
        return mapper.toResponse(existing);
    }

    private String generateReservationCode() {
        return "RSV-" + UUID.randomUUID().toString().replace("-", "")
                .substring(0, 24).toUpperCase(Locale.ROOT);
    }
}
