package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;

public interface RedemptionService {

    RedemptionResponse reserveRedemption(
            CreateRedemptionRequest request,
            String idempotencyKey
    );

    RedemptionResponse getReservation(
            String reservationCode,
            String customerId
    );

    RedemptionResponse confirmRedemption(
            String reservationCode,
            ConfirmRedemptionRequest request
    );

    RedemptionResponse releaseRedemption(
            String reservationCode,
            ReleaseRedemptionRequest request
    );
}
