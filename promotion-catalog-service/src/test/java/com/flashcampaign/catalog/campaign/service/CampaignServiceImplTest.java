package com.flashcampaign.catalog.campaign.service;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.mapper.CampaignMapper;
import com.flashcampaign.catalog.campaign.repository.CampaignRepository;
import com.flashcampaign.catalog.common.exception.ResourceNotFoundException;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import com.flashcampaign.catalog.offer.repository.OfferRepository;
import com.flashcampaign.catalog.offer.repository.OfferVersionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignServiceImplTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private OfferVersionRepository offerVersionRepository;

    @Mock
    private CampaignMapper campaignMapper;

    @InjectMocks
    private CampaignServiceImpl campaignService;

    // -------------------------------------------------------------------------
    // CREATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void createCampaign_shouldReturnResponse_whenRequestAndOfferVersionAreValid() {
        CreateCampaignRequest request = validCreateRequest();
        Offer offer = offer(OfferStatus.ACTIVE);
        OfferVersion offerVersion = offerVersion(offer, 1L);
        Campaign campaign = campaign(CampaignStatus.DRAFT, offerVersion);
        CampaignResponse expected = CampaignResponse.builder()
                .campaignCode("SUMMER2027")
                .promoCode("SUMMER20")
                .status(CampaignStatus.DRAFT)
                .build();

        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findByOfferIdAndVersionNumber(1L, 1L))
                .thenReturn(Optional.of(offerVersion));
        when(campaignMapper.toEntity(request, offerVersion)).thenReturn(campaign);
        when(campaignRepository.save(campaign)).thenReturn(campaign);
        when(campaignMapper.toResponse(campaign)).thenReturn(expected);

        CampaignResponse actual = campaignService.createCampaign(request);

        assertThat(actual).isSameAs(expected);
        verify(campaignRepository).existsByCampaignCode("SUMMER2027");
        verify(campaignRepository).existsByPromoCode("SUMMER20");
        verify(offerRepository).findById(1L);
        verify(offerVersionRepository).findByOfferIdAndVersionNumber(1L, 1L);
        verify(campaignMapper).toEntity(request, offerVersion);
        verify(campaignRepository).save(campaign);
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void createCampaign_shouldThrowException_whenDateRangeIsInvalid() {
        CreateCampaignRequest request = validCreateRequest();
        request.setEndAt(request.getStartAt());

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.createCampaign(request));

        verifyNoInteractions(campaignRepository, offerRepository,
                offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowException_whenCampaignCodeAlreadyExists() {
        CreateCampaignRequest request = validCreateRequest();
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> campaignService.createCampaign(request));

        assertThat(exception).hasMessageContaining("SUMMER2027");
        verify(campaignRepository).existsByCampaignCode("SUMMER2027");
        verify(campaignRepository, never()).existsByPromoCode(anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowException_whenPromoCodeAlreadyExists() {
        CreateCampaignRequest request = validCreateRequest();
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.createCampaign(request));

        verify(campaignRepository).existsByCampaignCode("SUMMER2027");
        verify(campaignRepository).existsByPromoCode("SUMMER20");
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowNotFound_whenOfferDoesNotExist() {
        CreateCampaignRequest request = validCreateRequest();
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.createCampaign(request));

        verify(offerRepository).findById(1L);
        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void createCampaign_shouldThrowException_whenOfferIsInactive() {
        CreateCampaignRequest request = validCreateRequest();
        Offer inactiveOffer = offer(OfferStatus.INACTIVE);

        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(inactiveOffer));

        assertThrows(IllegalStateException.class,
                () -> campaignService.createCampaign(request));

        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void createCampaign_shouldThrowNotFound_whenOfferVersionDoesNotExist() {
        CreateCampaignRequest request = validCreateRequest();
        Offer offer = offer(OfferStatus.ACTIVE);

        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findByOfferIdAndVersionNumber(1L, 1L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.createCampaign(request));

        verify(offerVersionRepository).findByOfferIdAndVersionNumber(1L, 1L);
        verifyNoInteractions(campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    // -------------------------------------------------------------------------
    // GET ALL CAMPAIGNS
    // -------------------------------------------------------------------------

    @Test
    void getAllCampaigns_shouldReturnMappedPage_whenCampaignsExist() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setStatus(CampaignStatus.ACTIVE);
        filters.setCampaignName("Summer");

        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        Page<Campaign> entityPage = new PageImpl<>(List.of(campaign), pageable, 1);
        CampaignResponse response = CampaignResponse.builder()
                .campaignCode("SUMMER2027").build();

        when(campaignRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable)))
                .thenReturn(entityPage);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        Page<CampaignResponse> result = campaignService.getAllCampaigns(filters, pageable);

        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getNumber()).isZero();
        verify(campaignRepository).findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable));
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getAllCampaigns_shouldReturnEmptyPage_whenNoCampaignsMatch() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Campaign> emptyPage = Page.empty(pageable);

        when(campaignRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable)))
                .thenReturn(emptyPage);

        Page<CampaignResponse> result =
                campaignService.getAllCampaigns(new CampaignFilterRequest(), pageable);

        assertThat(result.getContent()).isEmpty();
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET CAMPAIGN BY CODE
    // -------------------------------------------------------------------------

    @Test
    void getCampaignByCode_shouldReturnResponse_whenCampaignExists() {
        Campaign campaign = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        CampaignResponse response = CampaignResponse.builder().campaignCode("SUMMER2027").build();

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = campaignService.getCampaignByCode("SUMMER2027");

        assertThat(result).isSameAs(response);
        verify(campaignRepository).findByCampaignCode("SUMMER2027");
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getCampaignByCode_shouldThrowNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.getCampaignByCode("UNKNOWN"));

        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // UPDATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void updateCampaign_shouldUpdateDraftCampaign_whenRequestIsValid() {
        Offer offer = offer(OfferStatus.ACTIVE);
        OfferVersion offerVersion = offerVersion(offer, 2L);
        Campaign existing = campaign(CampaignStatus.DRAFT, offerVersion);
        existing.setVersion(0L);
        UpdateCampaignRequest request = validUpdateRequest();
        CampaignResponse expected = CampaignResponse.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Updated Summer Sale")
                .promoCode("SUMMER25")
                .status(CampaignStatus.DRAFT)
                .build();

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(existing));
        when(campaignRepository.existsByPromoCodeAndCampaignCodeNot("SUMMER25", "SUMMER2027"))
                .thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findByOfferIdAndVersionNumber(1L, 2L))
                .thenReturn(Optional.of(offerVersion));
        when(campaignRepository.saveAndFlush(existing)).thenReturn(existing);
        when(campaignMapper.toResponse(existing)).thenReturn(expected);

        CampaignResponse result = campaignService.updateCampaign("SUMMER2027", request);

        assertThat(result).isSameAs(expected);
        verify(campaignMapper).updateEntity(request, existing, offerVersion);
        verify(campaignRepository).saveAndFlush(existing);
    }

    @Test
    void updateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.updateCampaign("UNKNOWN", validUpdateRequest()));

        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenCampaignIsNotDraft() {
        Campaign active = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(active));

        assertThrows(IllegalStateException.class,
                () -> campaignService.updateCampaign("SUMMER2027", validUpdateRequest()));

        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenRequestVersionIsStale() {
        Campaign draft = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        draft.setVersion(4L);
        UpdateCampaignRequest request = validUpdateRequest();
        request.setVersion(3L);

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));

        assertThrows(IllegalStateException.class,
                () -> campaignService.updateCampaign("SUMMER2027", request));

        verify(campaignRepository, never()).existsByPromoCodeAndCampaignCodeNot(anyString(), anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenDateRangeIsInvalid() {
        Campaign draft = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        draft.setVersion(0L);
        UpdateCampaignRequest request = validUpdateRequest();
        request.setEndAt(request.getStartAt());

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.updateCampaign("SUMMER2027", request));

        verify(campaignRepository, never()).existsByPromoCodeAndCampaignCodeNot(anyString(), anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenPromoCodeBelongsToAnotherCampaign() {
        Campaign draft = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        draft.setVersion(0L);

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));
        when(campaignRepository.existsByPromoCodeAndCampaignCodeNot("SUMMER25", "SUMMER2027"))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.updateCampaign("SUMMER2027", validUpdateRequest()));

        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void updateCampaign_shouldReject_whenAssociatedOfferIsInactive() {
        Campaign draft = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        draft.setVersion(0L);
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));
        when(campaignRepository.existsByPromoCodeAndCampaignCodeNot("SUMMER25", "SUMMER2027"))
                .thenReturn(false);
        when(offerRepository.findById(1L))
                .thenReturn(Optional.of(offer(OfferStatus.INACTIVE)));

        assertThrows(IllegalStateException.class,
                () -> campaignService.updateCampaign("SUMMER2027", validUpdateRequest()));

        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    // -------------------------------------------------------------------------
    // ACTIVATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void activateCampaign_shouldActivateCampaign_whenEndDateIsInFuture() {
        Campaign campaign = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(5));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.ACTIVE).build();
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = campaignService.activateCampaign("SUMMER2027");

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(result).isSameAs(response);
        verify(campaignRepository).saveAndFlush(campaign);
    }

    @Test
    void activateCampaign_shouldReject_whenCampaignIsAlreadyActive() {
        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        assertThrows(IllegalStateException.class,
                () -> campaignService.activateCampaign("SUMMER2027"));

        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void activateCampaign_shouldReject_whenCampaignIsExpired() {
        Campaign campaign = campaign(CampaignStatus.EXPIRED, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        assertThrows(IllegalStateException.class,
                () -> campaignService.activateCampaign("SUMMER2027"));

        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void activateCampaign_shouldReject_whenEndDateHasPassed() {
        Campaign campaign = campaign(CampaignStatus.INACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        assertThrows(IllegalStateException.class,
                () -> campaignService.activateCampaign("SUMMER2027"));

        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void activateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.activateCampaign("UNKNOWN"));
    }

    // -------------------------------------------------------------------------
    // DEACTIVATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void deactivateCampaign_shouldDeactivateActiveCampaign() {
        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.INACTIVE).build();
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = campaignService.deactivateCampaign("SUMMER2027");

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.INACTIVE);
        assertThat(result).isSameAs(response);
        verify(campaignRepository).saveAndFlush(campaign);
    }

    @Test
    void deactivateCampaign_shouldReject_whenCampaignIsNotActive() {
        Campaign campaign = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        assertThrows(IllegalStateException.class,
                () -> campaignService.deactivateCampaign("SUMMER2027"));

        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void deactivateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.deactivateCampaign("UNKNOWN"));
    }

    // -------------------------------------------------------------------------
    // CLONE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void cloneCampaign_shouldCreateDraftClone_usingSourceOfferVersion() {
        Offer offer = offer(OfferStatus.ACTIVE);
        OfferVersion sourceVersion = offerVersion(offer, 2L);
        Campaign source = campaign(CampaignStatus.ACTIVE, sourceVersion);
        CloneCampaignRequest request = validCloneRequest();
        CampaignResponse response = CampaignResponse.builder()
                .campaignCode("SUMMER2028")
                .status(CampaignStatus.DRAFT)
                .build();

        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER28")).thenReturn(false);
        when(campaignRepository.save(any(Campaign.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(campaignMapper.toResponse(any(Campaign.class))).thenReturn(response);

        CampaignResponse result = campaignService.cloneCampaign("SUMMER2027", request);

        ArgumentCaptor<Campaign> captor = ArgumentCaptor.forClass(Campaign.class);
        verify(campaignRepository).save(captor.capture());
        Campaign clone = captor.getValue();

        assertThat(result).isSameAs(response);
        assertThat(clone.getCampaignCode()).isEqualTo("SUMMER2028");
        assertThat(clone.getPromoCode()).isEqualTo("SUMMER28");
        assertThat(clone.getStatus()).isEqualTo(CampaignStatus.DRAFT);
        assertThat(clone.getOfferVersion()).isSameAs(sourceVersion);
    }

    @Test
    void cloneCampaign_shouldThrowNotFound_whenSourceCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.cloneCampaign("UNKNOWN", validCloneRequest()));

        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenDateRangeIsInvalid() {
        CloneCampaignRequest request = validCloneRequest();
        request.setEndAt(request.getStartAt());
        Campaign source = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.cloneCampaign("SUMMER2027", request));

        verify(campaignRepository, never()).existsByCampaignCode(anyString());
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenNewCampaignCodeAlreadyExists() {
        Campaign source = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.cloneCampaign("SUMMER2027", validCloneRequest()));

        verify(campaignRepository, never()).existsByPromoCode(anyString());
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenNewPromoCodeAlreadyExists() {
        Campaign source = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER28")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.cloneCampaign("SUMMER2027", validCloneRequest()));

        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenSourceOfferIsInactive() {
        Campaign source = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.INACTIVE), 1L));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER28")).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> campaignService.cloneCampaign("SUMMER2027", validCloneRequest()));

        verify(campaignRepository, never()).save(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET ACTIVE CAMPAIGNS
    // -------------------------------------------------------------------------

    @Test
    void getActiveCampaigns_shouldReturnMappedPage() {
        Pageable pageable = PageRequest.of(0, 10);
        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        Page<Campaign> entityPage = new PageImpl<>(List.of(campaign), pageable, 1);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.ACTIVE).build();

        when(campaignRepository.findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                eq(CampaignStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(entityPage);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        Page<CampaignResponse> result = campaignService.getActiveCampaigns(pageable);

        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getActiveCampaigns_shouldReturnEmptyPage_whenNoActiveCampaignsExist() {
        Pageable pageable = PageRequest.of(0, 10);
        when(campaignRepository.findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                eq(CampaignStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        Page<CampaignResponse> result = campaignService.getActiveCampaigns(pageable);

        assertThat(result).isEmpty();
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET PUBLIC CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void getPublicCampaign_shouldReturnResponse_whenCampaignIsCurrentlyAvailable() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setStartAt(now.minusDays(1));
        campaign.setEndAt(now.plusDays(1));
        CampaignResponse response = CampaignResponse.builder().campaignCode("SUMMER2027").build();

        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(campaign));
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        CampaignResponse result = campaignService.getPublicCampaign("SUMMER2027");

        assertThat(result).isSameAs(response);
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getPublicCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.getPublicCampaign("UNKNOWN"));

        verifyNoInteractions(campaignMapper);
    }

    @Test
    void getPublicCampaign_shouldThrowNotFound_whenCampaignIsNotActiveOrOutsideDates() {
        Campaign campaign = campaign(CampaignStatus.INACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setStartAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(1));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(campaign));

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.getPublicCampaign("SUMMER2027"));

        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET PROMOTION DETAILS BY PROMO CODE
    // -------------------------------------------------------------------------

    @Test
    void getPromotionDetailsByPromoCode_shouldReturnDetails_whenCampaignIsAvailable() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Campaign campaign = campaign(CampaignStatus.ACTIVE, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setStartAt(now.minusDays(1));
        campaign.setEndAt(now.plusDays(1));
        CampaignPromotionDetailsResponse response = CampaignPromotionDetailsResponse.builder()
                .campaignCode("SUMMER2027")
                .promoCode("SUMMER20")
                .status(CampaignStatus.ACTIVE)
                .build();

        when(campaignRepository.findByPromoCode("SUMMER20")).thenReturn(Optional.of(campaign));
        when(campaignMapper.toPromotionDetailsResponse(campaign)).thenReturn(response);

        CampaignPromotionDetailsResponse result =
                campaignService.getPromotionDetailsByPromoCode("SUMMER20");

        assertThat(result).isSameAs(response);
        verify(campaignMapper).toPromotionDetailsResponse(campaign);
    }

    @Test
    void getPromotionDetailsByPromoCode_shouldThrowNotFound_whenPromoCodeDoesNotExist() {
        when(campaignRepository.findByPromoCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.getPromotionDetailsByPromoCode("UNKNOWN"));

        verifyNoInteractions(campaignMapper);
    }

    @Test
    void getPromotionDetailsByPromoCode_shouldThrowNotFound_whenCampaignIsUnavailable() {
        Campaign campaign = campaign(CampaignStatus.DRAFT, offerVersion(offer(OfferStatus.ACTIVE), 1L));
        campaign.setStartAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(1));
        when(campaignRepository.findByPromoCode("SUMMER20")).thenReturn(Optional.of(campaign));

        assertThrows(ResourceNotFoundException.class,
                () -> campaignService.getPromotionDetailsByPromoCode("SUMMER20"));

        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // TEST DATA HELPERS
    // -------------------------------------------------------------------------

    private static CreateCampaignRequest validCreateRequest() {
        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        return request;
    }

    private static UpdateCampaignRequest validUpdateRequest() {
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);
        return request;
    }

    private static CloneCampaignRequest validCloneRequest() {
        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));
        return request;
    }

    private static Offer offer(OfferStatus status) {
        return Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(status)
                .build();
    }

    private static OfferVersion offerVersion(Offer offer, Long versionNumber) {
        return OfferVersion.builder()
                .offer(offer)
                .versionNumber(versionNumber)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
    }

    private static Campaign campaign(CampaignStatus status, OfferVersion offerVersion) {
        return Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(status)
                .version(0L)
                .build();
    }
}
