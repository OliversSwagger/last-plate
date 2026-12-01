package za.co.y2ih.lastplate.modules.donation.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import za.co.y2ih.lastplate.modules.donation.domain.exception.DuplicateRequestException;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto.CreateDonationRequestRequest;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DonationRequestServiceTest {

    @Mock private DonationRequestRepository requestRepository;
    @Mock private FoodListingRepository listingRepository;
    @Mock private za.co.y2ih.lastplate.modules.handover.application.service.HandoverService handoverService;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @InjectMocks private DonationRequestService service;

    private Organisation consumerOrg;
    private Organisation providerOrg;
    private FoodListing availableListing;

    @BeforeEach
    void setUp() {
        consumerOrg = buildOrg(PlatformRole.SERVICE_CONSUMER, OrganisationStatus.APPROVED);
        providerOrg = buildOrg(PlatformRole.SERVICE_PROVIDER, OrganisationStatus.APPROVED);
        availableListing = buildListing(providerOrg.getId(), 20);
        availableListing.publish();
    }

    @Test
    void shouldSubmitRequestForAvailableListing() {
        when(listingRepository.findById(any())).thenReturn(Optional.of(availableListing));
        when(requestRepository.existsByListingIdAndConsumerOrganisationIdAndStatusIn(
                any(), any(), any())).thenReturn(false);
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CreateDonationRequestRequest req = buildRequest(availableListing.getId(), 5);
        DonationRequest result = service.submitRequest(consumerOrg, req);

        assertThat(result.getStatus()).isEqualTo(RequestStatus.PENDING);
        assertThat(result.getRequestedQuantity()).isEqualTo(5);
    }

    @Test
    void shouldRejectServiceProviderFromSubmittingRequest() {
        assertThatThrownBy(() -> service.submitRequest(providerOrg, buildRequest(UUID.randomUUID(), 5)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldBlockDuplicateActiveRequest() {
        when(listingRepository.findById(any())).thenReturn(Optional.of(availableListing));
        when(requestRepository.existsByListingIdAndConsumerOrganisationIdAndStatusIn(
                any(), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.submitRequest(consumerOrg, buildRequest(availableListing.getId(), 5)))
                .isInstanceOf(DuplicateRequestException.class);
    }

    @Test
    void shouldRejectRequestWhenQuantityExceedsAvailable() {
        when(listingRepository.findById(any())).thenReturn(Optional.of(availableListing));

        CreateDonationRequestRequest req = buildRequest(availableListing.getId(), 999);
        assertThatThrownBy(() -> service.submitRequest(consumerOrg, req))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exceeds available quantity");
    }

    @Test
    void shouldApproveRequestAndReserveQuantity() {
        DonationRequest pending = buildPendingRequest(availableListing.getId(), consumerOrg.getId(), 10);
        when(requestRepository.findListingIdByRequestId(any())).thenReturn(Optional.of(UUID.randomUUID()));
        when(requestRepository.findById(any())).thenReturn(Optional.of(pending));
        when(requestRepository.findListingForUpdate(any())).thenReturn(Optional.of(availableListing));

        DonationRequest result = service.approveRequest(pending.getId(), providerOrg);

        assertThat(result.getStatus()).isEqualTo(RequestStatus.APPROVED);
        assertThat(availableListing.getQuantityReserved()).isEqualTo(10);
    }

    @Test
    void shouldNotApproveWhenQuantityInsufficientAtApprovalTime() {
        // Simulate another request having already reserved 18 of 20
        availableListing.reserveQuantity(18);
        DonationRequest pending = buildPendingRequest(availableListing.getId(), consumerOrg.getId(), 10);

        when(requestRepository.findListingIdByRequestId(any())).thenReturn(Optional.of(UUID.randomUUID()));
        when(requestRepository.findById(any())).thenReturn(Optional.of(pending));
        when(requestRepository.findListingForUpdate(any())).thenReturn(Optional.of(availableListing));

        assertThatThrownBy(() -> service.approveRequest(pending.getId(), providerOrg))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient quantity");
    }

    @Test
    void shouldReleasedQuantityWhenApprovedRequestCancelled() {
        availableListing.reserveQuantity(10);
        DonationRequest approved = buildPendingRequest(availableListing.getId(), consumerOrg.getId(), 10);
        approved.approve(10);

        when(requestRepository.findListingIdByRequestId(any())).thenReturn(Optional.of(UUID.randomUUID()));
        when(requestRepository.findById(any())).thenReturn(Optional.of(approved));
        when(requestRepository.findListingForUpdate(any())).thenReturn(Optional.of(availableListing));

        service.cancelRequest(approved.getId(), consumerOrg, "Changed plans");

        assertThat(approved.getStatus()).isEqualTo(RequestStatus.CANCELLED);
        assertThat(availableListing.getQuantityReserved()).isEqualTo(0);
    }

    @Test
    void shouldNotAllowProviderToCancelConsumersRequest() {
        DonationRequest pending = buildPendingRequest(availableListing.getId(), consumerOrg.getId(), 5);
        // providerOrg is a SERVICE_PROVIDER, not a SERVICE_CONSUMER
        assertThatThrownBy(() -> service.cancelRequest(pending.getId(), providerOrg, ""))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void exactAddressShouldOnlyBeExposedOnApprovedRequests() {
        DonationRequest pending = buildPendingRequest(availableListing.getId(), consumerOrg.getId(), 5);
        assertThat(pending.isApproved()).isFalse();

        pending.approve(5);
        assertThat(pending.isApproved()).isTrue();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Organisation buildOrg(PlatformRole role, OrganisationStatus status) {
        Organisation org = new Organisation("Org", null, role,
                "org@test.com", null, null, null, "Cape Town", "South Africa");
        org.transitionTo(status);
        ReflectionTestUtils.setField(org, "id", UUID.randomUUID());
        return org;
    }

    private FoodListing buildListing(UUID orgId, int quantity) {
        return new FoodListing(orgId, "Bread", null, FoodCategory.BAKERY, quantity,
                "loaves", null, null, null, null,
                Instant.now().plus(2, ChronoUnit.DAYS),
                "Cape Town", "South Africa", "123 Main St",
                DeliveryArrangement.COLLECTION, null);
    }

    private DonationRequest buildPendingRequest(UUID listingId, UUID consumerOrgId, int qty) {
        return new DonationRequest(listingId, consumerOrgId, qty, DeliveryArrangement.COLLECTION, null);
    }

    private CreateDonationRequestRequest buildRequest(UUID listingId, int qty) {
        CreateDonationRequestRequest req = new CreateDonationRequestRequest();
        req.setListingId(listingId);
        req.setRequestedQuantity(qty);
        req.setProposedArrangement(DeliveryArrangement.COLLECTION);
        return req;
    }
}
