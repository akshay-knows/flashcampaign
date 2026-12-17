package com.flashcampaign.redemption.policy.service;

import com.flashcampaign.redemption.common.exception.ResourceAlreadyExistsException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.integration.catalog.client.PromotionCatalogClient;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignResponse;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignStatus;
import com.flashcampaign.redemption.policy.dto.request.CreateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.mapper.CampaignRedemptionPolicyMapper;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignRedemptionPolicyServiceImplTest {

    @Mock
    private CampaignRedemptionPolicyRepository policyRepository;

    @Mock
    private CustomerCampaignUsageRepository usageRepository;

    @Mock
    private PromotionCatalogClient catalogClient;

    @Mock
    private CampaignRedemptionPolicyMapper mapper;

    @InjectMocks
    private CampaignRedemptionPolicyServiceImpl service;

    @Test
    void createPolicyValidatesCampaignAndPersistsActivePolicy() {
        // Arrange
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(100);
        request.setMaxPerCustomer(2);
        CatalogCampaignResponse campaign = new CatalogCampaignResponse();
        campaign.setCampaignCode("CMP-1");
        campaign.setStatus(CatalogCampaignStatus.ACTIVE);
        CampaignRedemptionPolicy saved = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(100).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(campaign);
        when(policyRepository.existsByCampaignCode("CMP-1")).thenReturn(false);
        when(policyRepository.saveAndFlush(any(CampaignRedemptionPolicy.class))).thenReturn(saved);

        // Act
        service.createPolicy(" cmp-1 ", request);

        // Assert / Verify
        verify(catalogClient).getCampaignByCode("CMP-1");
        verify(policyRepository).saveAndFlush(argThat(policy ->
                policy.getCampaignCode().equals("CMP-1")
                        && policy.getMaxRedemptions() == 100
                        && policy.getMaxPerCustomer() == 2
                        && policy.getReservedCount() == 0
                        && policy.getConfirmedCount() == 0
                        && policy.getStatus() == PolicyStatus.ACTIVE));
    }

    @Test
    void createPolicyRejectsInvalidLimitsBeforeCatalogCall() {
        // Arrange
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10);
        request.setMaxPerCustomer(11);

        // Act / Assert
        assertThrows(IllegalArgumentException.class, () -> service.createPolicy("CMP-1", request));
        verifyNoInteractions(catalogClient);
        verifyNoInteractions(policyRepository);
    }

    @Test
    void createPolicyRejectsExistingPolicy() {
        // Arrange
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10);
        request.setMaxPerCustomer(1);
        CatalogCampaignResponse campaign = new CatalogCampaignResponse();
        campaign.setCampaignCode("CMP-1");
        campaign.setStatus(CatalogCampaignStatus.ACTIVE);
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(campaign);
        when(policyRepository.existsByCampaignCode("CMP-1")).thenReturn(true);

        // Act / Assert
        assertThrows(ResourceAlreadyExistsException.class, () -> service.createPolicy("CMP-1", request));
        verify(policyRepository, never()).saveAndFlush(any());
    }

    @Test
    void getPolicyNormalizesCampaignCodeAndReturnsMappedEntity() {
        // Arrange
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(1).confirmedCount(2)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCode("CMP-1")).thenReturn(Optional.of(policy));

        // Act
        service.getPolicy(" cmp-1 ");

        // Assert / Verify
        verify(policyRepository).findByCampaignCode("CMP-1");
        verify(mapper).toResponse(policy);
    }

    @Test
    void getPolicyThrowsWhenPolicyDoesNotExist() {
        // Arrange
        when(policyRepository.findByCampaignCode("CMP-404")).thenReturn(Optional.empty());

        // Act / Assert
        assertThrows(ResourceNotFoundException.class, () -> service.getPolicy("CMP-404"));
    }

    @Test
    void updatePolicyRejectsLowerLimitThanCurrentAllocation() {
        // Arrange
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(5);
        request.setMaxPerCustomer(2);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(3).confirmedCount(3)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));

        // Act / Assert
        assertThrows(IllegalArgumentException.class, () -> service.updatePolicy("CMP-1", request));
        verify(usageRepository, never()).findMaximumUsageByCampaignCode(anyString());
        verify(policyRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatePolicyRejectsPerCustomerLimitBelowExistingUsage() {
        // Arrange
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(20);
        request.setMaxPerCustomer(1);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(2).confirmedCount(3)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findMaximumUsageByCampaignCode("CMP-1")).thenReturn(2);

        // Act / Assert
        assertThrows(IllegalArgumentException.class, () -> service.updatePolicy("CMP-1", request));
        verify(policyRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatePolicyStatusRejectsNullAndSameStatus() {
        // Arrange
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));

        // Act / Assert
        assertThrows(IllegalArgumentException.class, () -> service.updatePolicyStatus("CMP-1", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.updatePolicyStatus("CMP-1", PolicyStatus.ACTIVE));
        verify(policyRepository, never()).saveAndFlush(any());
    }
}