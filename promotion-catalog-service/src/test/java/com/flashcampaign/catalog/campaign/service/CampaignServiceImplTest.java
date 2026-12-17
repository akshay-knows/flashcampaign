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
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Test;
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
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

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
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.ACTIVE)
                .build();
        OfferVersion offerVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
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

        // ACT
        CampaignResponse actual = campaignService.createCampaign(request);

        // ASSERT
        assertThat(actual).isSameAs(expected);
        // VERIFY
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
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        request.setEndAt(request.getStartAt());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verifyNoInteractions(campaignRepository, offerRepository,
                offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowException_whenCampaignCodeAlreadyExists() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(true);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("SUMMER2027");
        // VERIFY
        verify(campaignRepository).existsByCampaignCode("SUMMER2027");
        verify(campaignRepository, never()).existsByPromoCode(anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowException_whenPromoCodeAlreadyExists() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(true);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(campaignRepository).existsByCampaignCode("SUMMER2027");
        verify(campaignRepository).existsByPromoCode("SUMMER20");
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void createCampaign_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verify(offerRepository).findById(1L);
        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void createCampaign_shouldThrowException_whenOfferIsInactive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        Offer inactiveOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.INACTIVE)
                .build();

        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(inactiveOffer));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void createCampaign_shouldThrowNotFound_whenOfferVersionDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER2027");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer promotional campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 1, 31, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.ACTIVE)
                .build();

        when(campaignRepository.existsByCampaignCode("SUMMER2027")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER20")).thenReturn(false);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findByOfferIdAndVersionNumber(1L, 1L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.createCampaign(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verify(offerVersionRepository).findByOfferIdAndVersionNumber(1L, 1L);
        verifyNoInteractions(campaignMapper);
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    // -------------------------------------------------------------------------
    // GET ALL CAMPAIGNS
    // -------------------------------------------------------------------------

    @Test
    void getAllCampaigns_shouldReturnMappedPage_whenCampaignsExist() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        CampaignFilterRequest filters = new CampaignFilterRequest();
        filters.setStatus(CampaignStatus.ACTIVE);
        filters.setCampaignName("Summer");

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        Page<Campaign> entityPage = new PageImpl<>(List.of(campaign), pageable, 1);
        CampaignResponse response = CampaignResponse.builder()
                .campaignCode("SUMMER2027").build();

        when(campaignRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable)))
                .thenReturn(entityPage);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        Page<CampaignResponse> result = campaignService.getAllCampaigns(filters, pageable);

        // ASSERT
        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getNumber()).isZero();

        // VERIFY
        verify(campaignRepository).findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable));
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getAllCampaigns_shouldReturnEmptyPage_whenNoCampaignsMatch() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Pageable pageable = PageRequest.of(0, 10);
        Page<Campaign> emptyPage = Page.empty(pageable);

        when(campaignRepository.findAll(
                org.mockito.ArgumentMatchers.<Specification<Campaign>>any(), eq(pageable)))
                .thenReturn(emptyPage);

        // ACT
        Page<CampaignResponse> result =
                campaignService.getAllCampaigns(new CampaignFilterRequest(), pageable);

        // ASSERT
        assertThat(result.getContent()).isEmpty();
        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET CAMPAIGN BY CODE
    // -------------------------------------------------------------------------

    @Test
    void getCampaignByCode_shouldReturnResponse_whenCampaignExists() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        CampaignResponse response = CampaignResponse.builder().campaignCode("SUMMER2027").build();

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        CampaignResponse result = campaignService.getCampaignByCode("SUMMER2027");

        // ASSERT
        assertThat(result).isSameAs(response);
        // VERIFY
        verify(campaignRepository).findByCampaignCode("SUMMER2027");
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getCampaignByCode_shouldThrowNotFound_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.getCampaignByCode("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(campaignMapper);

    }

    // -------------------------------------------------------------------------
    // UPDATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void updateCampaign_shouldUpdateDraftCampaign_whenRequestIsValid() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.ACTIVE)
                .build();
        OfferVersion offerVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        Campaign existing = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        existing.setVersion(0L);
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);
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

        // ACT
        CampaignResponse result = campaignService.updateCampaign("SUMMER2027", request);

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(campaignMapper).updateEntity(request, existing, offerVersion);
        verify(campaignRepository).saveAndFlush(existing);
    }

    @Test
    void updateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("UNKNOWN", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenCampaignIsNotDraft() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign active = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(active));

        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenRequestVersionIsStale() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign draft = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        draft.setVersion(4L);
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);
        request.setVersion(3L);

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).existsByPromoCodeAndCampaignCodeNot(anyString(), anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenDateRangeIsInvalid() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign draft = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        draft.setVersion(0L);
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);
        request.setEndAt(request.getStartAt());

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(campaignRepository, never()).existsByPromoCodeAndCampaignCodeNot(anyString(), anyString());
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
    }

    @Test
    void updateCampaign_shouldReject_whenPromoCodeBelongsToAnotherCampaign() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign draft = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        draft.setVersion(0L);

        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));
        when(campaignRepository.existsByPromoCodeAndCampaignCodeNot("SUMMER25", "SUMMER2027"))
                .thenReturn(true);

        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verifyNoInteractions(offerRepository, offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void updateCampaign_shouldReject_whenAssociatedOfferIsInactive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign draft = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        draft.setVersion(0L);
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(draft));
        when(campaignRepository.existsByPromoCodeAndCampaignCodeNot("SUMMER25", "SUMMER2027"))
                .thenReturn(false);
        when(offerRepository.findById(1L))
                .thenReturn(Optional.of(Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.INACTIVE)
                .build()));

        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated Summer Sale");
        request.setPromoCode("SUMMER25");
        request.setDescription("Updated summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 1, 5, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 2, 5, 23, 59));
        request.setOfferId(1L);
        request.setOfferVersionNumber(2L);

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.updateCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, campaignMapper);
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    // -------------------------------------------------------------------------
    // ACTIVATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void activateCampaign_shouldActivateCampaign_whenEndDateIsInFuture() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(5));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.ACTIVE).build();
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        CampaignResponse result = campaignService.activateCampaign("SUMMER2027");

        // ASSERT
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(result).isSameAs(response);
        // VERIFY
        verify(campaignRepository).saveAndFlush(campaign);
    }

    @Test
    void activateCampaign_shouldReject_whenCampaignIsAlreadyActive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.activateCampaign("SUMMER2027"));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void activateCampaign_shouldReject_whenCampaignIsExpired() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.EXPIRED)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.activateCampaign("SUMMER2027"));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void activateCampaign_shouldReject_whenEndDateHasPassed() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.INACTIVE)
                .version(0L)
                .build();
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).minusSeconds(1));
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.activateCampaign("SUMMER2027"));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
    }

    @Test
    void activateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.activateCampaign("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);
    

        // VERIFY
        // No additional interaction verification is needed for this result-focused test.
    }

    // -------------------------------------------------------------------------
    // DEACTIVATE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void deactivateCampaign_shouldDeactivateActiveCampaign() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));
        when(campaignRepository.saveAndFlush(campaign)).thenReturn(campaign);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.INACTIVE).build();
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        CampaignResponse result = campaignService.deactivateCampaign("SUMMER2027");

        // ASSERT
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.INACTIVE);
        assertThat(result).isSameAs(response);
        // VERIFY
        verify(campaignRepository).saveAndFlush(campaign);
    }

    @Test
    void deactivateCampaign_shouldReject_whenCampaignIsNotActive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027"))
                .thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.deactivateCampaign("SUMMER2027"));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).saveAndFlush(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void deactivateCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.deactivateCampaign("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);
    

        // VERIFY
        // No additional interaction verification is needed for this result-focused test.
    }

    // -------------------------------------------------------------------------
    // CLONE CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void cloneCampaign_shouldCreateDraftClone_usingSourceOfferVersion() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .status(OfferStatus.ACTIVE)
                .build();
        OfferVersion sourceVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        Campaign source = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(sourceVersion)
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));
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

        // ACT
        CampaignResponse result = campaignService.cloneCampaign("SUMMER2027", request);

        ArgumentCaptor<Campaign> captor = ArgumentCaptor.forClass(Campaign.class);
        // VERIFY
        verify(campaignRepository).save(captor.capture());
        Campaign clone = captor.getValue();

        // ASSERT
        assertThat(result).isSameAs(response);
        assertThat(clone.getCampaignCode()).isEqualTo("SUMMER2028");
        assertThat(clone.getPromoCode()).isEqualTo("SUMMER28");
        assertThat(clone.getStatus()).isEqualTo(CampaignStatus.DRAFT);
        assertThat(clone.getOfferVersion()).isSameAs(sourceVersion);
    }

    @Test
    void cloneCampaign_shouldThrowNotFound_whenSourceCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.cloneCampaign("UNKNOWN", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenDateRangeIsInvalid() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));
        request.setEndAt(request.getStartAt());
        Campaign source = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.cloneCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(campaignRepository, never()).existsByCampaignCode(anyString());
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenNewCampaignCodeAlreadyExists() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign source = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(true);

        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.cloneCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(campaignRepository, never()).existsByPromoCode(anyString());
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenNewPromoCodeAlreadyExists() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign source = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER28")).thenReturn(true);

        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.cloneCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(campaignRepository, never()).save(any(Campaign.class));
    }

    @Test
    void cloneCampaign_shouldReject_whenSourceOfferIsInactive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign source = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.INACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(source));
        when(campaignRepository.existsByCampaignCode("SUMMER2028")).thenReturn(false);
        when(campaignRepository.existsByPromoCode("SUMMER28")).thenReturn(false);

        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("SUMMER2028");
        request.setCampaignName("Summer Sale 2028");
        request.setPromoCode("SUMMER28");
        request.setDescription("Cloned summer campaign");
        request.setStartAt(LocalDateTime.of(2030, 6, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2030, 6, 30, 23, 59));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.cloneCampaign("SUMMER2027", request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(campaignRepository, never()).save(any(Campaign.class));
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET ACTIVE CAMPAIGNS
    // -------------------------------------------------------------------------

    @Test
    void getActiveCampaigns_shouldReturnMappedPage() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Pageable pageable = PageRequest.of(0, 10);
        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        Page<Campaign> entityPage = new PageImpl<>(List.of(campaign), pageable, 1);
        CampaignResponse response = CampaignResponse.builder().status(CampaignStatus.ACTIVE).build();

        when(campaignRepository.findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                eq(CampaignStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(entityPage);
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        Page<CampaignResponse> result = campaignService.getActiveCampaigns(pageable);

        // ASSERT
        assertThat(result.getContent()).containsExactly(response);
        assertThat(result.getTotalElements()).isEqualTo(1);
        // VERIFY
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getActiveCampaigns_shouldReturnEmptyPage_whenNoActiveCampaignsExist() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Pageable pageable = PageRequest.of(0, 10);
        when(campaignRepository.findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                eq(CampaignStatus.ACTIVE), any(LocalDateTime.class), any(LocalDateTime.class), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        // ACT
        Page<CampaignResponse> result = campaignService.getActiveCampaigns(pageable);

        // ASSERT
        assertThat(result).isEmpty();
        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET PUBLIC CAMPAIGN
    // -------------------------------------------------------------------------

    @Test
    void getPublicCampaign_shouldReturnResponse_whenCampaignIsCurrentlyAvailable() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        campaign.setStartAt(now.minusDays(1));
        campaign.setEndAt(now.plusDays(1));
        CampaignResponse response = CampaignResponse.builder().campaignCode("SUMMER2027").build();

        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(campaign));
        when(campaignMapper.toResponse(campaign)).thenReturn(response);

        // ACT
        CampaignResponse result = campaignService.getPublicCampaign("SUMMER2027");

        // ASSERT
        assertThat(result).isSameAs(response);
        // VERIFY
        verify(campaignMapper).toResponse(campaign);
    }

    @Test
    void getPublicCampaign_shouldThrowNotFound_whenCampaignDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByCampaignCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.getPublicCampaign("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void getPublicCampaign_shouldThrowNotFound_whenCampaignIsNotActiveOrOutsideDates() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.INACTIVE)
                .version(0L)
                .build();
        campaign.setStartAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(1));
        when(campaignRepository.findByCampaignCode("SUMMER2027")).thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.getPublicCampaign("SUMMER2027"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

    // -------------------------------------------------------------------------
    // GET PROMOTION DETAILS BY PROMO CODE
    // -------------------------------------------------------------------------

    @Test
    void getPromotionDetailsByPromoCode_shouldReturnDetails_whenCampaignIsAvailable() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.ACTIVE)
                .version(0L)
                .build();
        campaign.setStartAt(now.minusDays(1));
        campaign.setEndAt(now.plusDays(1));
        CampaignPromotionDetailsResponse response = CampaignPromotionDetailsResponse.builder()
                .campaignCode("SUMMER2027")
                .promoCode("SUMMER20")
                .status(CampaignStatus.ACTIVE)
                .build();

        when(campaignRepository.findByPromoCode("SUMMER20")).thenReturn(Optional.of(campaign));
        when(campaignMapper.toPromotionDetailsResponse(campaign)).thenReturn(response);

        // ACT
        CampaignPromotionDetailsResponse result =
                campaignService.getPromotionDetailsByPromoCode("SUMMER20");

        // ASSERT
        assertThat(result).isSameAs(response);
        // VERIFY
        verify(campaignMapper).toPromotionDetailsResponse(campaign);
    }

    @Test
    void getPromotionDetailsByPromoCode_shouldThrowNotFound_whenPromoCodeDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(campaignRepository.findByPromoCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.getPromotionDetailsByPromoCode("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

    @Test
    void getPromotionDetailsByPromoCode_shouldThrowNotFound_whenCampaignIsUnavailable() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Campaign campaign = Campaign.builder()
                .campaignCode("SUMMER2027")
                .campaignName("Summer Sale")
                .promoCode("SUMMER20")
                .description("Campaign test data")
                .startAt(LocalDateTime.of(2030, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2030, 1, 31, 23, 59))
                .offerVersion(OfferVersion.builder()
                        .offer(Offer.builder()
                                .offerCode("SUMMER-OFFER")
                                .offerName("Summer Discount")
                                .status(OfferStatus.ACTIVE)
                                .build())
                        .versionNumber(1L)
                        .offerType(OfferType.PERCENTAGE)
                        .discountValue(new BigDecimal("20"))
                        .currency("INR")
                        .minimumCartValue(new BigDecimal("500"))
                        .maximumDiscountAmount(new BigDecimal("200"))
                        .build())
                .status(CampaignStatus.DRAFT)
                .version(0L)
                .build();
        campaign.setStartAt(LocalDateTime.now(ZoneOffset.UTC).minusDays(1));
        campaign.setEndAt(LocalDateTime.now(ZoneOffset.UTC).plusDays(1));
        when(campaignRepository.findByPromoCode("SUMMER20")).thenReturn(Optional.of(campaign));

        // ACT
        Throwable thrown = catchThrowable(() -> campaignService.getPromotionDetailsByPromoCode("SUMMER20"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(campaignMapper);
    }

}
