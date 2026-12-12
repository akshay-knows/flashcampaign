package com.flashcampaign.redemption.policy.controller;

import com.flashcampaign.redemption.policy.dto.request.CreateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdatePolicyStatusRequest;
import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.service.CampaignRedemptionPolicyService;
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
@RequestMapping("/api/v1/admin/campaigns/{campaignCode}/redemption-policy")
public class CampaignRedemptionPolicyController {

    private final CampaignRedemptionPolicyService policyService;

    // ============================================================
    // CREATE REDEMPTION POLICY
    // ============================================================

    /*
     * POST /api/v1/admin/campaigns/{campaignCode}/redemption-policy
     *
     * Sample request:
     *
     * {
     *   "maxRedemptions": 1000,
     *   "maxPerCustomer": 2
     * }
     *
     * Creates redemption limits for an existing campaign.
     */
    @PostMapping
    public ResponseEntity<CampaignRedemptionPolicyResponse> createPolicy(

            @PathVariable
            @NotBlank(message = "Campaign code is required")
            String campaignCode,

            @Valid @RequestBody
            CreateCampaignRedemptionPolicyRequest request) {

        log.info(
                "REST request received to create redemption policy. campaignCode={}",
                campaignCode
        );

        CampaignRedemptionPolicyResponse response =
                policyService.createPolicy(campaignCode, request);

        log.info(
                "Redemption policy created successfully. campaignCode={}, policyId={}",
                campaignCode,
                response.getId()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // ============================================================
    // GET REDEMPTION POLICY
    // ============================================================

    /*
     * GET /api/v1/admin/campaigns/{campaignCode}/redemption-policy
     *
     * Retrieves campaign redemption limits and current capacity.
     */
    @GetMapping
    public ResponseEntity<CampaignRedemptionPolicyResponse> getPolicy(

            @PathVariable
            @NotBlank(message = "Campaign code is required")
            String campaignCode) {

        log.info(
                "REST request received to retrieve redemption policy. campaignCode={}",
                campaignCode
        );

        CampaignRedemptionPolicyResponse response =
                policyService.getPolicy(campaignCode);

        return ResponseEntity.ok(response);
    }

    // ============================================================
    // UPDATE REDEMPTION LIMITS
    // ============================================================

    /*
     * PATCH /api/v1/admin/campaigns/{campaignCode}/redemption-policy
     *
     * Sample request:
     *
     * {
     *   "maxRedemptions": 2000,
     *   "maxPerCustomer": 3
     * }
     *
     * Existing allocated capacity and individual customer usage
     * must not exceed the newly configured limits.
     */
    @PatchMapping
    public ResponseEntity<CampaignRedemptionPolicyResponse> updatePolicy(

            @PathVariable
            @NotBlank(message = "Campaign code is required")
            String campaignCode,

            @Valid @RequestBody
            UpdateCampaignRedemptionPolicyRequest request) {

        log.info(
                "REST request received to update redemption policy. campaignCode={}",
                campaignCode
        );

        CampaignRedemptionPolicyResponse response =
                policyService.updatePolicy(campaignCode, request);

        log.info(
                "Redemption policy updated successfully. campaignCode={}",
                campaignCode
        );

        return ResponseEntity.ok(response);
    }

    // ============================================================
    // ACTIVATE / DEACTIVATE POLICY
    // ============================================================

    /*
     * PATCH /api/v1/admin/campaigns/{campaignCode}/redemption-policy/status
     *
     * Sample request:
     *
     * {
     *   "status": "INACTIVE"
     * }
     *
     * Only new reservations are blocked when the policy is INACTIVE.
     * Existing reservations must still be confirmable, releasable,
     * or eligible for expiry processing.
     */
    @PatchMapping("/status")
    public ResponseEntity<CampaignRedemptionPolicyResponse> updatePolicyStatus(

            @PathVariable
            @NotBlank(message = "Campaign code is required")
            String campaignCode,

            @Valid @RequestBody
            UpdatePolicyStatusRequest request) {

        log.info(
                "REST request received to update policy status. campaignCode={}, requestedStatus={}",
                campaignCode,
                request.getStatus()
        );

        CampaignRedemptionPolicyResponse response =
                policyService.updatePolicyStatus(
                        campaignCode,
                        request.getStatus()
                );

        log.info(
                "Policy status updated successfully. campaignCode={}, status={}",
                campaignCode,
                response.getStatus()
        );

        return ResponseEntity.ok(response);
    }
}