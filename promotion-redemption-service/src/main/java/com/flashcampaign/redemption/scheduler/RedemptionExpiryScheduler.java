package com.flashcampaign.redemption.scheduler;

import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.redemption.service.RedemptionLifecycleTransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedemptionExpiryScheduler {

    private final RedemptionRepository redemptionRepository;
    private final RedemptionLifecycleTransactionService lifecycleService;
    private final Clock clock;

    @Value("${redemption.expiry.batch-size:100}")
    private int batchSize;

    @Scheduled(fixedDelayString = "${redemption.expiry.fixed-delay-ms:30000}")
    public void expireReservations() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<String> reservationCodes = redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, batchSize));

        if (reservationCodes.isEmpty()) {
            return;
        }

        log.info("Reservation expiry scan found candidates. count={}", reservationCodes.size());
        int expiredCount = 0;

        for (String reservationCode : reservationCodes) {
            try {
                if (lifecycleService.expireIfDue(reservationCode)) {
                    expiredCount++;
                }
            } catch (Exception exception) {
                // Keep processing the batch; failed candidates can be retried next scan.
                log.error("Failed to expire reservation. reservationCode={}",
                        reservationCode, exception);
            }
        }

        log.info("Reservation expiry scan completed. candidates={}, expired={}",
                reservationCodes.size(), expiredCount);
    }
}
