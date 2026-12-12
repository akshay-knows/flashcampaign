package com.flashcampaign.redemption.policy.service;

import com.flashcampaign.redemption.common.exception.CatalogServiceUnavailableException;
import com.flashcampaign.redemption.common.exception.ResourceAlreadyExistsException;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignRedemptionPolicyServiceImpl implements CampaignRedemptionPolicyService {

    private final CampaignRedemptionPolicyRepository policyRepository;
    private final CustomerCampaignUsageRepository usageRepository;
    private final PromotionCatalogClient catalogClient;
    private final CampaignRedemptionPolicyMapper mapper;

    @Override
    public CampaignRedemptionPolicyResponse createPolicy(
            String campaignCode,
            CreateCampaignRedemptionPolicyRequest request) {

        String normalizedCode = normalizeCampaignCode(campaignCode);
        validateLimits(request.getMaxRedemptions(), request.getMaxPerCustomer());

        // Verify Catalog ownership before writing locally; do not hold a DB transaction during HTTP.
        validateCampaignExists(normalizedCode);

        if (policyRepository.existsByCampaignCode(normalizedCode)) {
            throw new ResourceAlreadyExistsException(
                    "A redemption policy already exists for campaign: " + normalizedCode);
        }

        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode(normalizedCode)
                .maxRedemptions(request.getMaxRedemptions())
                .maxPerCustomer(request.getMaxPerCustomer())
                .reservedCount(0)
                .confirmedCount(0)
                .status(PolicyStatus.ACTIVE)
                .build();

        try {
            CampaignRedemptionPolicy saved = policyRepository.saveAndFlush(policy);
            log.info("Redemption policy created. campaignCode={}, policyId={}, maxRedemptions={}, maxPerCustomer={}",
                    normalizedCode, saved.getId(), saved.getMaxRedemptions(), saved.getMaxPerCustomer());
            return mapper.toResponse(saved);
        } catch (DataIntegrityViolationException exception) {
            log.warn("Policy creation collided with a concurrent insert. campaignCode={}", normalizedCode);
            throw new ResourceAlreadyExistsException(
                    "A redemption policy already exists for campaign: " + normalizedCode);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public CampaignRedemptionPolicyResponse getPolicy(String campaignCode) {
        String normalizedCode = normalizeCampaignCode(campaignCode);
        CampaignRedemptionPolicy policy = policyRepository.findByCampaignCode(normalizedCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Redemption policy not found for campaign: " + normalizedCode));
        return mapper.toResponse(policy);
    }

    @Override
    @Transactional
    public CampaignRedemptionPolicyResponse updatePolicy(
            String campaignCode,
            UpdateCampaignRedemptionPolicyRequest request) {

        String normalizedCode = normalizeCampaignCode(campaignCode);
        validateLimits(request.getMaxRedemptions(), request.getMaxPerCustomer());

        CampaignRedemptionPolicy policy = lockPolicy(normalizedCode);
        int allocatedCapacity = policy.getReservedCount() + policy.getConfirmedCount();

        if (request.getMaxRedemptions() < allocatedCapacity) {
            throw new IllegalArgumentException(
                    "Maximum redemptions cannot be lower than currently reserved and confirmed redemptions.");
        }

        // Because the policy row is locked, new reservations for this campaign wait
        // until this limit update commits.
        Integer maximumCustomerUsage = usageRepository.findMaximumUsageByCampaignCode(normalizedCode);
        if (request.getMaxPerCustomer() < maximumCustomerUsage) {
            throw new IllegalArgumentException(
                    "Maximum per customer cannot be lower than an existing customer's reserved and confirmed usage.");
        }

        policy.setMaxRedemptions(request.getMaxRedemptions());
        policy.setMaxPerCustomer(request.getMaxPerCustomer());
        CampaignRedemptionPolicy updated = policyRepository.saveAndFlush(policy);

        log.info("Redemption policy limits updated. campaignCode={}, maxRedemptions={}, maxPerCustomer={}",
                normalizedCode, updated.getMaxRedemptions(), updated.getMaxPerCustomer());
        return mapper.toResponse(updated);
    }

    @Override
    @Transactional
    public CampaignRedemptionPolicyResponse updatePolicyStatus(String campaignCode, PolicyStatus status) {
        String normalizedCode = normalizeCampaignCode(campaignCode);
        if (status == null) {
            throw new IllegalArgumentException("Policy status is required.");
        }

        CampaignRedemptionPolicy policy = lockPolicy(normalizedCode);
        if (policy.getStatus() == status) {
            throw new IllegalArgumentException("Redemption policy is already " + status + ".");
        }

        policy.setStatus(status);
        CampaignRedemptionPolicy updated = policyRepository.saveAndFlush(policy);
        log.info("Redemption policy status updated. campaignCode={}, status={}", normalizedCode, status);
        return mapper.toResponse(updated);
    }

    private void validateCampaignExists(String campaignCode) {
        try {
            CatalogCampaignResponse campaign = catalogClient.getCampaignByCode(campaignCode);

            if (campaign == null
                    || !campaignCode.equalsIgnoreCase(campaign.getCampaignCode())
                    || campaign.getStatus() == null) {
                throw new CatalogServiceUnavailableException(
                        "Catalog Service returned an invalid campaign response.", null);
            }

            if (campaign.getStatus() == CatalogCampaignStatus.EXPIRED) {
                throw new IllegalArgumentException(
                        "A redemption policy cannot be created for an expired campaign.");
            }

            log.info("Campaign validated with Catalog Service. campaignCode={}, status={}",
                    campaignCode, campaign.getStatus());
        } catch (FeignException.NotFound exception) {
            throw new ResourceNotFoundException(
                    "Campaign not found in Promotion Catalog Service: " + campaignCode);
        } catch (FeignException exception) {
            log.error("Catalog lookup failed while creating policy. campaignCode={}, httpStatus={}",
                    campaignCode, exception.status(), exception);
            throw new CatalogServiceUnavailableException(
                    "Unable to validate campaign with Promotion Catalog Service.", exception);
        }
    }

    private CampaignRedemptionPolicy lockPolicy(String campaignCode) {
        return policyRepository.findByCampaignCodeForUpdate(campaignCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Redemption policy not found for campaign: " + campaignCode));
    }

    private void validateLimits(Integer maxRedemptions, Integer maxPerCustomer) {
        if (maxRedemptions == null || maxPerCustomer == null
                || maxRedemptions <= 0 || maxPerCustomer <= 0) {
            throw new IllegalArgumentException("Redemption limits must be greater than zero.");
        }
        if (maxPerCustomer > maxRedemptions) {
            throw new IllegalArgumentException(
                    "Maximum per customer cannot exceed maximum total redemptions.");
        }
    }

    private String normalizeCampaignCode(String campaignCode) {
        if (!StringUtils.hasText(campaignCode)) {
            throw new IllegalArgumentException("Campaign code is required.");
        }
        return campaignCode.trim().toUpperCase(Locale.ROOT);
    }
}
