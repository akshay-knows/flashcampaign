package com.flashcampaign.redemption.policy.service;

import com.flashcampaign.redemption.common.exception.CatalogServiceUnavailableException;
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
import feign.FeignException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignRedemptionPolicyServiceImplTest {

    @Mock private CampaignRedemptionPolicyRepository policyRepository;
    @Mock private CustomerCampaignUsageRepository usageRepository;
    @Mock private PromotionCatalogClient catalogClient;
    @Mock private CampaignRedemptionPolicyMapper mapper;

    @InjectMocks
    private CampaignRedemptionPolicyServiceImpl service;

    @Test
    void createPolicyValidatesCatalogCampaignAndPersistsActivePolicy() {
        // TEST TYPE: PRIMARY METHOD TEST - create policy
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(100); request.setMaxPerCustomer(2);
        CatalogCampaignResponse campaign = new CatalogCampaignResponse();
        campaign.setCampaignCode("CMP-1"); campaign.setStatus(CatalogCampaignStatus.ACTIVE);
        CampaignRedemptionPolicy saved = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(100).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(campaign);
        when(policyRepository.existsByCampaignCode("CMP-1")).thenReturn(false);
        when(policyRepository.saveAndFlush(any(CampaignRedemptionPolicy.class))).thenReturn(saved);
        when(mapper.toResponse(saved)).thenReturn(
                com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").maxRedemptions(100).maxPerCustomer(2)
                        .status(PolicyStatus.ACTIVE).build());

        // ACT
        var actual = service.createPolicy(" cmp-1 ", request);

        // ASSERT
        assertNotNull(actual);
        assertEquals("CMP-1", actual.getCampaignCode());
        assertEquals(100, actual.getMaxRedemptions());
        assertEquals(2, actual.getMaxPerCustomer());
        // VERIFY
        verify(catalogClient).getCampaignByCode("CMP-1");
        verify(policyRepository).existsByCampaignCode("CMP-1");
        verify(policyRepository).saveAndFlush(argThat(policy ->
                "CMP-1".equals(policy.getCampaignCode())
                        && policy.getMaxRedemptions() == 100
                        && policy.getMaxPerCustomer() == 2
                        && policy.getReservedCount() == 0
                        && policy.getConfirmedCount() == 0
                        && policy.getStatus() == PolicyStatus.ACTIVE));
        verify(mapper).toResponse(saved);
    }

    @Test
    void createPolicyRejectsBlankCampaignCodeBeforeExternalOrDatabaseCalls() {
        // TEST TYPE: NEGATIVE TEST - required campaign code
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);

        // ACT
        // ASSERT
        assertThrows(IllegalArgumentException.class, () -> service.createPolicy("  ", request));
        // VERIFY
        verifyNoInteractions(catalogClient, policyRepository, mapper);
    }

    @Test
    void createPolicyRejectsNullZeroAndNegativeLimits() {
        // TEST TYPE: NEGATIVE / BOUNDARY TEST - policy limit validation
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest missingTotal = new CreateCampaignRedemptionPolicyRequest();
        missingTotal.setMaxPerCustomer(1);
        CreateCampaignRedemptionPolicyRequest missingPerCustomer = new CreateCampaignRedemptionPolicyRequest();
        missingPerCustomer.setMaxRedemptions(10);
        CreateCampaignRedemptionPolicyRequest zero = new CreateCampaignRedemptionPolicyRequest();
        zero.setMaxRedemptions(0); zero.setMaxPerCustomer(1);
        CreateCampaignRedemptionPolicyRequest negative = new CreateCampaignRedemptionPolicyRequest();
        negative.setMaxRedemptions(10); negative.setMaxPerCustomer(-1);
        CreateCampaignRedemptionPolicyRequest perCustomerExceedsTotal = new CreateCampaignRedemptionPolicyRequest();
        perCustomerExceedsTotal.setMaxRedemptions(2); perCustomerExceedsTotal.setMaxPerCustomer(3);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.createPolicy("CMP-1", missingTotal)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.createPolicy("CMP-1", missingPerCustomer)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.createPolicy("CMP-1", zero)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.createPolicy("CMP-1", negative)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.createPolicy("CMP-1", perCustomerExceedsTotal))
        );
        // VERIFY
        verifyNoInteractions(catalogClient, policyRepository, mapper);
    }

    @Test
    void createPolicyRejectsWhenCatalogCampaignIsMissingOrResponseIsMalformed() {
        // TEST TYPE: NEGATIVE TEST - invalid Catalog integration response
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        CatalogCampaignResponse wrongCode = new CatalogCampaignResponse();
        wrongCode.setCampaignCode("OTHER"); wrongCode.setStatus(CatalogCampaignStatus.ACTIVE);
        CatalogCampaignResponse missingStatus = new CatalogCampaignResponse();
        missingStatus.setCampaignCode("CMP-1");
        when(catalogClient.getCampaignByCode("CMP-1"))
                .thenReturn(null, wrongCode, missingStatus);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(CatalogServiceUnavailableException.class,
                        () -> service.createPolicy("CMP-1", request)),
                () -> assertThrows(CatalogServiceUnavailableException.class,
                        () -> service.createPolicy("CMP-1", request)),
                () -> assertThrows(CatalogServiceUnavailableException.class,
                        () -> service.createPolicy("CMP-1", request))
        );
        // VERIFY
        verify(catalogClient, times(3)).getCampaignByCode("CMP-1");
        verifyNoInteractions(policyRepository, mapper);
    }

    @Test
    void createPolicyRejectsExpiredCampaign() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST - expired campaign cannot receive policy
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        CatalogCampaignResponse expiredCampaign = new CatalogCampaignResponse();
        expiredCampaign.setCampaignCode("CMP-1");
        expiredCampaign.setStatus(CatalogCampaignStatus.EXPIRED);
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(expiredCampaign);

        // ACT
        // ASSERT
        assertThrows(IllegalArgumentException.class, () -> service.createPolicy("CMP-1", request));
        // VERIFY
        verify(catalogClient).getCampaignByCode("CMP-1");
        verifyNoInteractions(policyRepository, mapper);
    }

    @Test
    void createPolicyTranslatesCatalogNotFoundToResourceNotFound() {
        // TEST TYPE: NEGATIVE TEST - Catalog 404
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(catalogClient.getCampaignByCode("CMP-1")).thenThrow(notFound);

        // ACT
        // ASSERT
        assertThrows(ResourceNotFoundException.class, () -> service.createPolicy("CMP-1", request));
        // VERIFY
        verify(catalogClient).getCampaignByCode("CMP-1");
        verifyNoInteractions(policyRepository, mapper);
    }

    @Test
    void createPolicyTranslatesCatalogServerFailureToServiceUnavailable() {
        // TEST TYPE: NEGATIVE TEST - Catalog 5xx / transport failure
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        FeignException failure = mock(FeignException.class);
        when(failure.status()).thenReturn(503);
        when(catalogClient.getCampaignByCode("CMP-1")).thenThrow(failure);

        // ACT
        // ASSERT
        assertThrows(CatalogServiceUnavailableException.class, () -> service.createPolicy("CMP-1", request));
        // VERIFY
        verify(catalogClient).getCampaignByCode("CMP-1");
        verifyNoInteractions(policyRepository, mapper);
    }

    @Test
    void createPolicyRejectsWhenPolicyAlreadyExists() {
        // TEST TYPE: NEGATIVE TEST - duplicate policy
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        CatalogCampaignResponse campaign = new CatalogCampaignResponse();
        campaign.setCampaignCode("CMP-1"); campaign.setStatus(CatalogCampaignStatus.ACTIVE);
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(campaign);
        when(policyRepository.existsByCampaignCode("CMP-1")).thenReturn(true);

        // ACT
        // ASSERT
        assertThrows(ResourceAlreadyExistsException.class, () -> service.createPolicy("CMP-1", request));
        // VERIFY
        verify(policyRepository, never()).saveAndFlush(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void createPolicyTranslatesConcurrentUniqueConstraintCollisionToAlreadyExists() {
        // TEST TYPE: EDGE-CASE / CONCURRENCY TEST - another request inserts policy first
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(10); request.setMaxPerCustomer(1);
        CatalogCampaignResponse campaign = new CatalogCampaignResponse();
        campaign.setCampaignCode("CMP-1"); campaign.setStatus(CatalogCampaignStatus.ACTIVE);
        when(catalogClient.getCampaignByCode("CMP-1")).thenReturn(campaign);
        when(policyRepository.existsByCampaignCode("CMP-1")).thenReturn(false);
        when(policyRepository.saveAndFlush(any(CampaignRedemptionPolicy.class)))
                .thenThrow(new DataIntegrityViolationException("unique key collision"));

        // ACT
        // ASSERT
        assertThrows(ResourceAlreadyExistsException.class, () -> service.createPolicy("CMP-1", request));
        // VERIFY
        verify(policyRepository).saveAndFlush(any(CampaignRedemptionPolicy.class));
        verifyNoInteractions(mapper);
    }

    @Test
    void getPolicyNormalizesCampaignCodeAndMapsFoundPolicy() {
        // TEST TYPE: PRIMARY METHOD TEST - retrieve policy
        // ARRANGE
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(1).confirmedCount(2)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCode("CMP-1")).thenReturn(Optional.of(policy));

        // ACT
        service.getPolicy(" cmp-1 ");

        // ASSERT
        // VERIFY
        verify(policyRepository).findByCampaignCode("CMP-1");
        verify(mapper).toResponse(policy);
    }

    @Test
    void getPolicyRejectsBlankCodeAndMissingPolicy() {
        // TEST TYPE: NEGATIVE TEST - invalid lookup key and missing row
        // ARRANGE
        when(policyRepository.findByCampaignCode("CMP-404")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> service.getPolicy(" ")),
                () -> assertThrows(ResourceNotFoundException.class, () -> service.getPolicy("CMP-404"))
        );
        // VERIFY
        verify(policyRepository).findByCampaignCode("CMP-404");
        verifyNoInteractions(mapper);
    }

    @Test
    void updatePolicyUpdatesLimitsWhenTheyDoNotReduceAllocatedUsage() {
        // TEST TYPE: PRIMARY METHOD TEST - update policy limits
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(50); request.setMaxPerCustomer(5);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(20).maxPerCustomer(2).reservedCount(3).confirmedCount(4)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findMaximumUsageByCampaignCode("CMP-1")).thenReturn(3);
        when(policyRepository.saveAndFlush(policy)).thenReturn(policy);
        when(mapper.toResponse(policy)).thenReturn(
                com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").maxRedemptions(50).maxPerCustomer(5).build());

        // ACT
        var response = service.updatePolicy(" cmp-1 ", request);

        // ASSERT
        assertEquals(50, policy.getMaxRedemptions());
        assertEquals(5, policy.getMaxPerCustomer());
        assertEquals(50, response.getMaxRedemptions());
        // VERIFY
        verify(policyRepository).findByCampaignCodeForUpdate("CMP-1");
        verify(usageRepository).findMaximumUsageByCampaignCode("CMP-1");
        verify(policyRepository).saveAndFlush(policy);
        verify(mapper).toResponse(policy);
    }

    @Test
    void updatePolicyRejectsInvalidLimitsAndLimitsBelowAllocatedUsage() {
        // TEST TYPE: NEGATIVE / BOUNDARY TESTS - invalid limits and already allocated capacity
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest nullLimit = new UpdateCampaignRedemptionPolicyRequest();
        nullLimit.setMaxRedemptions(null); nullLimit.setMaxPerCustomer(1);
        UpdateCampaignRedemptionPolicyRequest invalidRelation = new UpdateCampaignRedemptionPolicyRequest();
        invalidRelation.setMaxRedemptions(2); invalidRelation.setMaxPerCustomer(3);
        UpdateCampaignRedemptionPolicyRequest belowAllocated = new UpdateCampaignRedemptionPolicyRequest();
        belowAllocated.setMaxRedemptions(5); belowAllocated.setMaxPerCustomer(2);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(3).confirmedCount(3)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.updatePolicy("CMP-1", nullLimit)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.updatePolicy("CMP-1", invalidRelation)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.updatePolicy("CMP-1", belowAllocated))
        );
        // VERIFY
        verify(usageRepository, never()).findMaximumUsageByCampaignCode(anyString());
        verify(policyRepository, never()).saveAndFlush(any());
    }


    @Test
    void updatePolicyAllowsLimitsExactlyEqualToCurrentAllocatedUsage() {
        // TEST TYPE: EDGE-CASE TEST - limits may equal current allocations
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(5);
        request.setMaxPerCustomer(3);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(4).reservedCount(2).confirmedCount(3)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findMaximumUsageByCampaignCode("CMP-1")).thenReturn(3);
        when(policyRepository.saveAndFlush(policy)).thenReturn(policy);
        when(mapper.toResponse(policy)).thenReturn(
                com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").maxRedemptions(5).maxPerCustomer(3).build());

        // ACT
        var response = service.updatePolicy("CMP-1", request);

        // ASSERT
        assertEquals(5, response.getMaxRedemptions());
        assertEquals(3, response.getMaxPerCustomer());
        assertEquals(5, policy.getReservedCount() + policy.getConfirmedCount());
        // VERIFY
        verify(usageRepository).findMaximumUsageByCampaignCode("CMP-1");
        verify(policyRepository).saveAndFlush(policy);
        verify(mapper).toResponse(policy);
    }

    @Test
    void updatePolicyRejectsPerCustomerLimitBelowHighestExistingCustomerUsage() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST - do not lower per-customer limit below existing use
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(20); request.setMaxPerCustomer(1);
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(2).confirmedCount(3)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findMaximumUsageByCampaignCode("CMP-1")).thenReturn(2);

        // ACT
        // ASSERT
        assertThrows(IllegalArgumentException.class, () -> service.updatePolicy("CMP-1", request));
        // VERIFY
        verify(policyRepository, never()).saveAndFlush(any());
    }

    @Test
    void updatePolicyRejectsWhenPolicyCannotBeFoundForUpdate() {
        // TEST TYPE: NEGATIVE TEST - policy row missing
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(20); request.setMaxPerCustomer(2);
        when(policyRepository.findByCampaignCodeForUpdate("CMP-404")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(ResourceNotFoundException.class, () -> service.updatePolicy("CMP-404", request));
        // VERIFY
        verifyNoInteractions(usageRepository, mapper);
    }

    @Test
    void updatePolicyStatusChangesActivePolicyToInactive() {
        // TEST TYPE: PRIMARY METHOD TEST - status transition
        // ARRANGE
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(policyRepository.saveAndFlush(policy)).thenReturn(policy);
        when(mapper.toResponse(policy)).thenReturn(
                com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").status(PolicyStatus.INACTIVE).build());

        // ACT
        var response = service.updatePolicyStatus(" cmp-1 ", PolicyStatus.INACTIVE);

        // ASSERT
        assertEquals(PolicyStatus.INACTIVE, policy.getStatus());
        assertEquals(PolicyStatus.INACTIVE, response.getStatus());
        // VERIFY
        verify(policyRepository).saveAndFlush(policy);
        verify(mapper).toResponse(policy);
        verifyNoInteractions(usageRepository, catalogClient);
    }

    @Test
    void updatePolicyStatusRejectsNullSameStatusAndMissingPolicy() {
        // TEST TYPE: NEGATIVE TESTS - status required, no-op transition, and missing policy
        // ARRANGE
        CampaignRedemptionPolicy activePolicy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(activePolicy));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-404")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.updatePolicyStatus("CMP-1", null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.updatePolicyStatus("CMP-1", PolicyStatus.ACTIVE)),
                () -> assertThrows(ResourceNotFoundException.class,
                        () -> service.updatePolicyStatus("CMP-404", PolicyStatus.INACTIVE))
        );
        // VERIFY
        verify(policyRepository, never()).saveAndFlush(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void updatePolicyStatusReactivatesInactivePolicy() {
        // TEST TYPE: PRIMARY METHOD TEST - reactivation transition
        // ARRANGE
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.INACTIVE).build();
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(policyRepository.saveAndFlush(policy)).thenReturn(policy);
        when(mapper.toResponse(policy)).thenReturn(
                com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").status(PolicyStatus.ACTIVE).build());

        // ACT
        var response = service.updatePolicyStatus("CMP-1", PolicyStatus.ACTIVE);

        // ASSERT
        assertEquals(PolicyStatus.ACTIVE, policy.getStatus());
        assertEquals(PolicyStatus.ACTIVE, response.getStatus());
        // VERIFY
        verify(policyRepository).saveAndFlush(policy);
        verify(mapper).toResponse(policy);
        verifyNoInteractions(usageRepository, catalogClient);
    }

}
