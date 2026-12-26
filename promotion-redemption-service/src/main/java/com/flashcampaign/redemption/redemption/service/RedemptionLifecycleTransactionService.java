package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.service.RedemptionAnalyticsOutboxWriter;
import com.flashcampaign.redemption.common.exception.RedemptionConflictException;
import com.flashcampaign.redemption.common.exception.ReservationExpiredException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class RedemptionLifecycleTransactionService {

    private final RedemptionRepository redemptionRepository;
    private final CampaignRedemptionPolicyRepository policyRepository;
    private final CustomerCampaignUsageRepository usageRepository;
    private final RedemptionMapper mapper;
    private final RedemptionAnalyticsOutboxWriter analyticsOutboxWriter;
    private final Clock clock;

    /*
     * If the reservation has expired, we persist the EXPIRED transition and free
     * capacity before returning HTTP 409. The exception is explicitly no-rollback.
     */
    @Transactional(noRollbackFor = ReservationExpiredException.class)
    public RedemptionResponse confirm(String reservationCode, ConfirmRedemptionRequest request) {
        LockedAggregate aggregate = lockRedemptionAggregate(reservationCode);
        Redemption redemption = aggregate.redemption();

        if (redemption.getStatus() == RedemptionStatus.CONFIRMED) {
            if (request.getOrderReference().trim().equals(redemption.getOrderReference())) {
                log.info("Idempotent confirmation received. reservationCode={}, orderReference={}",
                        reservationCode, request.getOrderReference());
                return mapper.toResponse(redemption);
            }
            throw new RedemptionConflictException(
                    "Reservation has already been confirmed for another order.");
        }

        if (redemption.getStatus() != RedemptionStatus.RESERVED) {
            throw new RedemptionConflictException(
                    "Only RESERVED redemptions can be confirmed. Current status: " + redemption.getStatus());
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (!redemption.getExpiresAt().isAfter(now)) {
            decrementReservedCounters(aggregate.policy(), aggregate.usage());
            markExpired(redemption, now);
            policyRepository.save(aggregate.policy());
            usageRepository.save(aggregate.usage());
            redemptionRepository.saveAndFlush(redemption);
            analyticsOutboxWriter.append(
                    redemption, RedemptionAnalyticsEventType.REDEMPTION_EXPIRED,
                    now, RedemptionStatus.RESERVED);

            log.info("Expired reservation rejected during confirmation. reservationCode={}", reservationCode);
            throw new ReservationExpiredException(
                    "Reservation has expired and cannot be confirmed.");
        }

        decrementReservedCounters(aggregate.policy(), aggregate.usage());
        aggregate.policy().setConfirmedCount(aggregate.policy().getConfirmedCount() + 1);
        aggregate.usage().setConfirmedCount(aggregate.usage().getConfirmedCount() + 1);

        redemption.setStatus(RedemptionStatus.CONFIRMED);
        redemption.setOrderReference(request.getOrderReference().trim());
        redemption.setConfirmedAt(now);

        policyRepository.save(aggregate.policy());
        usageRepository.save(aggregate.usage());
        Redemption confirmed = redemptionRepository.saveAndFlush(redemption);
        analyticsOutboxWriter.append(
                confirmed, RedemptionAnalyticsEventType.REDEMPTION_CONFIRMED,
                now, RedemptionStatus.RESERVED);

        log.info("Redemption confirmed. reservationCode={}, orderReference={}, discountAmount={}",
                reservationCode, confirmed.getOrderReference(), confirmed.getDiscountAmount());
        return mapper.toResponse(confirmed);
    }

    @Transactional
    public RedemptionResponse release(String reservationCode, ReleaseRedemptionRequest request) {
        LockedAggregate aggregate = lockRedemptionAggregate(reservationCode);
        Redemption redemption = aggregate.redemption();
        RedemptionStatus previousStatus = redemption.getStatus();

        if (redemption.getStatus() == RedemptionStatus.RELEASED
                || redemption.getStatus() == RedemptionStatus.EXPIRED) {
            log.info("Idempotent release received for terminal reservation. reservationCode={}, status={}",
                    reservationCode, redemption.getStatus());
            return mapper.toResponse(redemption);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (redemption.getStatus() == RedemptionStatus.RESERVED) {
            decrementReservedCounters(aggregate.policy(), aggregate.usage());

            if (!redemption.getExpiresAt().isAfter(now)) {
                markExpired(redemption, now);
            } else {
                redemption.setStatus(RedemptionStatus.RELEASED);
                redemption.setReleasedAt(now);
                redemption.setReleaseReason(request.getReason().trim());
            }
        } else if (redemption.getStatus() == RedemptionStatus.CONFIRMED) {
            // A post-confirmation order cancellation reverses the consumed campaign/customer usage.
            decrementConfirmedCounters(aggregate.policy(), aggregate.usage());
            redemption.setStatus(RedemptionStatus.RELEASED);
            redemption.setReleasedAt(now);
            redemption.setReleaseReason(request.getReason().trim());
        } else {
            throw new RedemptionConflictException(
                    "Redemption cannot be released from status: " + redemption.getStatus());
        }

        policyRepository.save(aggregate.policy());
        usageRepository.save(aggregate.usage());
        Redemption updated = redemptionRepository.saveAndFlush(redemption);
        RedemptionAnalyticsEventType eventType =
                updated.getStatus() == RedemptionStatus.EXPIRED
                        ? RedemptionAnalyticsEventType.REDEMPTION_EXPIRED
                        : RedemptionAnalyticsEventType.REDEMPTION_RELEASED;
        analyticsOutboxWriter.append(updated, eventType, now, previousStatus);

        log.info("Redemption release processed. reservationCode={}, status={}, reason={}",
                reservationCode, updated.getStatus(), updated.getReleaseReason());
        return mapper.toResponse(updated);
    }

    @Transactional
    public boolean expireIfDue(String reservationCode) {
        LockedAggregate aggregate = lockRedemptionAggregate(reservationCode);
        Redemption redemption = aggregate.redemption();

        if (redemption.getStatus() != RedemptionStatus.RESERVED) {
            return false;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (redemption.getExpiresAt().isAfter(now)) {
            return false;
        }

        decrementReservedCounters(aggregate.policy(), aggregate.usage());
        markExpired(redemption, now);
        policyRepository.save(aggregate.policy());
        usageRepository.save(aggregate.usage());
        redemptionRepository.saveAndFlush(redemption);
        analyticsOutboxWriter.append(
                redemption, RedemptionAnalyticsEventType.REDEMPTION_EXPIRED,
                now, RedemptionStatus.RESERVED);

        log.info("Reservation expired by scheduler. reservationCode={}, campaignCode={}",
                reservationCode, redemption.getCampaignCode());
        return true;
    }

    private LockedAggregate lockRedemptionAggregate(String reservationCode) {
        // Initial read is only to obtain immutable campaign/customer keys. Actual row is locked last.
        Redemption snapshot = redemptionRepository.findByReservationCode(reservationCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found: " + reservationCode));

        // Keep this exact order in all counter-changing operations to reduce deadlock risk.
        CampaignRedemptionPolicy policy = policyRepository.findByCampaignCodeForUpdate(snapshot.getCampaignCode())
                .orElseThrow(() -> new IllegalStateException(
                        "Redemption policy is missing for an existing reservation."));
        CustomerCampaignUsage usage = usageRepository.findByCampaignCodeAndCustomerIdForUpdate(
                        snapshot.getCampaignCode(), snapshot.getCustomerId())
                .orElseThrow(() -> new IllegalStateException(
                        "Customer usage is missing for an existing reservation."));
        Redemption redemption = redemptionRepository.findByReservationCodeForUpdate(reservationCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found: " + reservationCode));

        return new LockedAggregate(policy, usage, redemption);
    }

    private void decrementReservedCounters(
            CampaignRedemptionPolicy policy, CustomerCampaignUsage usage) {
        if (policy.getReservedCount() <= 0 || usage.getReservedCount() <= 0) {
            throw new IllegalStateException("Reserved redemption counters are inconsistent.");
        }
        policy.setReservedCount(policy.getReservedCount() - 1);
        usage.setReservedCount(usage.getReservedCount() - 1);
    }

    private void decrementConfirmedCounters(
            CampaignRedemptionPolicy policy, CustomerCampaignUsage usage) {
        if (policy.getConfirmedCount() <= 0 || usage.getConfirmedCount() <= 0) {
            throw new IllegalStateException("Confirmed redemption counters are inconsistent.");
        }
        policy.setConfirmedCount(policy.getConfirmedCount() - 1);
        usage.setConfirmedCount(usage.getConfirmedCount() - 1);
    }

    private void markExpired(Redemption redemption, LocalDateTime now) {
        redemption.setStatus(RedemptionStatus.EXPIRED);
        redemption.setExpiredAt(now);
        redemption.setReleaseReason("RESERVATION_TTL_EXPIRED");
    }

    private record LockedAggregate(
            CampaignRedemptionPolicy policy,
            CustomerCampaignUsage usage,
            Redemption redemption
    ) { }
}
