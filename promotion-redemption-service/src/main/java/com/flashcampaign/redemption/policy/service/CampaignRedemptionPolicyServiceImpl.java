package com.flashcampaign.redemption.policy.service;

import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.integration.catalog.client.PromotionCatalogClient;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignResponse;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignStatus;
import com.flashcampaign.redemption.policy.dto.request.CreateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;

import com.flashcampaign.redemption.policy.mapper.CampaignRedemptionPolicyMapper;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import feign.FeignException;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignRedemptionPolicyServiceImpl
        implements CampaignRedemptionPolicyService {

    private final CampaignRedemptionPolicyRepository policyRepository;

    private final CustomerCampaignUsageRepository usageRepository;

    private final PromotionCatalogClient promotionCatalogClient;

    private final CampaignRedemptionPolicyMapper policyMapper;

    // ============================================================
    // CREATE POLICY
    // ============================================================

    @Override
    public CampaignRedemptionPolicyResponse createPolicy(
            String campaignCode,
            CreateCampaignRedemptionPolicyRequest request) {

        log.info(
                "Starting redemption policy creation. campaignCode={}",
                campaignCode
        );

        // Step 1: Validate requested redemption limits.
        validateLimits(
                request.getMaxRedemptions(),
                request.getMaxPerCustomer()
        );

        // Step 2: Verify the campaign exists in Catalog Service.
        validateCampaignInCatalog(campaignCode);

        // Step 3: Check whether a policy already exists.
        if (policyRepository.existsByCampaignCode(campaignCode)) {

            log.warn(
                    "Policy creation rejected. Policy already exists. campaignCode={}",
                    campaignCode
            );

            throw new IllegalArgumentException(
                    "A redemption policy already exists for campaign: "
                            + campaignCode
            );
        }

        // Step 4: Build the policy entity.
        CampaignRedemptionPolicy policy =
                CampaignRedemptionPolicy.builder()
                        .campaignCode(campaignCode)
                        .maxRedemptions(request.getMaxRedemptions())
                        .maxPerCustomer(request.getMaxPerCustomer())
                        .reservedCount(0)
                        .confirmedCount(0)
                        .status(PolicyStatus.ACTIVE)
                        .build();

        // Step 5: Persist policy.
        try {

            CampaignRedemptionPolicy savedPolicy =
                    policyRepository.saveAndFlush(policy);

            log.info(
                    "Redemption policy created successfully. campaignCode={}, policyId={}",
                    campaignCode,
                    savedPolicy.getId()
            );

            return policyMapper.toResponse(savedPolicy);

        } catch (DataIntegrityViolationException exception) {

            // The unique constraint protects against concurrent creation.
            log.warn(
                    "Policy creation failed due to a database constraint. campaignCode={}",
                    campaignCode
            );

            throw new IllegalArgumentException(
                    "A redemption policy already exists or violates a database constraint.",
                    exception
            );
        }
    }

    // ============================================================
    // GET POLICY
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public CampaignRedemptionPolicyResponse getPolicy(String campaignCode) {

        log.info(
                "Fetching redemption policy. campaignCode={}",
                campaignCode
        );

        CampaignRedemptionPolicy policy =
                policyRepository.findByCampaignCode(campaignCode)
                        .orElseThrow(() -> {
                            log.warn(
                                    "Redemption policy not found. campaignCode={}",
                                    campaignCode
                            );

                            return new ResourceNotFoundException(
                                    "Redemption policy not found for campaign: "
                                            + campaignCode
                            );
                        });

        return policyMapper.toResponse(policy);
    }

    // ============================================================
    // UPDATE POLICY LIMITS
    // ============================================================

    @Override
    @Transactional
    public CampaignRedemptionPolicyResponse updatePolicy(
            String campaignCode,
            UpdateCampaignRedemptionPolicyRequest request) {

        log.info(
                "Starting redemption policy update. campaignCode={}",
                campaignCode
        );

        // Step 1: Validate the requested limits.
        validateLimits(
                request.getMaxRedemptions(),
                request.getMaxPerCustomer()
        );

        // Step 2: Lock the policy row.
        CampaignRedemptionPolicy policy =
                getPolicyForUpdate(campaignCode);

        // Step 3: Calculate currently allocated capacity.
        int allocatedCapacity =
                policy.getReservedCount() + policy.getConfirmedCount();

        // Step 4: Prevent reducing the total limit below allocated usage.
        if (request.getMaxRedemptions() < allocatedCapacity) {

            log.warn(
                    "Policy update rejected. New maximum is below allocated capacity. campaignCode={}, allocated={}, requested={}",
                    campaignCode,
                    allocatedCapacity,
                    request.getMaxRedemptions()
            );

            throw new IllegalArgumentException(
                    "Maximum redemptions cannot be lower than already reserved and confirmed redemptions."
            );
        }

        // Step 5: Find highest usage by any individual customer.
        Integer maximumCustomerUsage =
                usageRepository.findMaximumUsageByCampaignCode(campaignCode);

        // Step 6: Prevent reducing the customer limit below existing usage.
        if (request.getMaxPerCustomer() < maximumCustomerUsage) {

            log.warn(
                    "Policy update rejected. New per-customer limit is below existing usage. campaignCode={}, currentMaximumUsage={}, requested={}",
                    campaignCode,
                    maximumCustomerUsage,
                    request.getMaxPerCustomer()
            );

            throw new IllegalArgumentException(
                    "Maximum per customer cannot be lower than an existing customer's reserved and confirmed usage."
            );
        }

        // Step 7: Apply new limits.
        policy.setMaxRedemptions(request.getMaxRedemptions());
        policy.setMaxPerCustomer(request.getMaxPerCustomer());

        // Step 8: Persist changes.
        CampaignRedemptionPolicy updatedPolicy =
                policyRepository.saveAndFlush(policy);

        log.info(
                "Redemption policy updated successfully. campaignCode={}, maxRedemptions={}, maxPerCustomer={}",
                campaignCode,
                updatedPolicy.getMaxRedemptions(),
                updatedPolicy.getMaxPerCustomer()
        );

        return policyMapper.toResponse(updatedPolicy);
    }

    // ============================================================
    // ACTIVATE / DEACTIVATE POLICY
    // ============================================================

    @Override
    @Transactional
    public CampaignRedemptionPolicyResponse updatePolicyStatus(
            String campaignCode,
            PolicyStatus status) {

        log.info(
                "Starting redemption policy status update. campaignCode={}, requestedStatus={}",
                campaignCode,
                status
        );

        if (status == null) {

            throw new IllegalArgumentException(
                    "Policy status is required."
            );
        }

        // Step 1: Lock policy row before updating status.
        CampaignRedemptionPolicy policy =
                getPolicyForUpdate(campaignCode);

        // Step 2: Check whether status is already the same.
        if (policy.getStatus() == status) {

            log.warn(
                    "Policy already has requested status. campaignCode={}, status={}",
                    campaignCode,
                    status
            );

            throw new IllegalStateException(
                    "Redemption policy is already " + status + "."
            );
        }

        // Step 3: Update status.
        policy.setStatus(status);

        // Step 4: Persist status change.
        CampaignRedemptionPolicy updatedPolicy =
                policyRepository.saveAndFlush(policy);

        log.info(
                "Redemption policy status updated. campaignCode={}, status={}",
                campaignCode,
                updatedPolicy.getStatus()
        );

        return policyMapper.toResponse(updatedPolicy);
    }

    // ============================================================
    // PRIVATE HELPER METHODS
    // ============================================================

    /*
     * Validates that the configured limits are logically consistent.
     */
    private void validateLimits(
            Integer maxRedemptions,
            Integer maxPerCustomer) {

        if (maxRedemptions == null || maxPerCustomer == null
                || maxRedemptions <= 0 || maxPerCustomer <= 0) {

            throw new IllegalArgumentException(
                    "Redemption limits must be greater than zero."
            );
        }

        if (maxPerCustomer > maxRedemptions) {

            throw new IllegalArgumentException(
                    "Maximum per customer cannot exceed maximum total redemptions."
            );
        }
    }

    /*
     * Verifies the campaign in the external Promotion Catalog Service.
     *
     * DRAFT, ACTIVE and INACTIVE campaigns may have a policy configured.
     * EXPIRED campaigns cannot receive a new redemption policy.
     */
    private void validateCampaignInCatalog(String campaignCode) {

        log.debug(
                "Validating campaign against Promotion Catalog Service. campaignCode={}",
                campaignCode
        );

        CatalogCampaignResponse campaign;

        try {

            campaign =
                    promotionCatalogClient.getCampaignByCode(campaignCode);

        } catch (FeignException.NotFound exception) {

            throw new ResourceNotFoundException(
                    "Campaign not found in Promotion Catalog Service: "
                            + campaignCode
            );

        } catch (FeignException exception) {

            log.error(
                    "Catalog Service communication failed. campaignCode={}, status={}",
                    campaignCode,
                    exception.status(),
                    exception
            );

            throw new IllegalStateException(
                    "Unable to validate campaign with Promotion Catalog Service.",
                    exception
            );
        }

        if (campaign == null
                || campaign.getCampaignCode() == null
                || !campaignCode.equals(campaign.getCampaignCode())
                || campaign.getStatus() == null) {

            throw new IllegalStateException(
                    "Promotion Catalog Service returned an invalid campaign response."
            );
        }

        if (campaign.getStatus() == CatalogCampaignStatus.EXPIRED) {

            throw new IllegalStateException(
                    "Cannot configure a redemption policy for an expired campaign."
            );
        }

        log.debug(
                "Campaign validated successfully. campaignCode={}, status={}",
                campaignCode,
                campaign.getStatus()
        );
    }

    /*
     * Retrieves and exclusively locks an existing policy.
     * This method must be called inside a transaction.
     */
    private CampaignRedemptionPolicy getPolicyForUpdate(
            String campaignCode) {

        return policyRepository.findByCampaignCodeForUpdate(campaignCode)
                .orElseThrow(() -> {

                    log.warn(
                            "Redemption policy not found. campaignCode={}",
                            campaignCode
                    );

                    return new ResourceNotFoundException(
                            "Redemption policy not found for campaign: "
                                    + campaignCode
                    );
                });
    }
}