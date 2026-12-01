package za.co.y2ih.lastplate.modules.handover.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.handover.domain.model.Handover;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;
import za.co.y2ih.lastplate.modules.handover.infrastructure.persistence.HandoverRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HandoverServiceTest {

    @Mock private HandoverRepository handoverRepository;
    @Mock private DonationRequestRepository donationRequestRepository;
    @Mock private FoodListingRepository foodListingRepository;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @InjectMocks private HandoverService service;

    private Organisation providerOrg;
    private Organisation consumerOrg;

    @BeforeEach
    void setUp() {
        providerOrg = approvedOrg(PlatformRole.SERVICE_PROVIDER);
        consumerOrg = approvedOrg(PlatformRole.SERVICE_CONSUMER);
    }

    @Test
    void shouldStartAtPendingProviderConfirmationForCollection() {
        Handover h = newHandover(DeliveryArrangement.COLLECTION, null);
        assertThat(h.getStatus()).isEqualTo(HandoverStatus.PENDING_PROVIDER_CONFIRMATION);
    }

    @Test
    void shouldRequireFeeAcceptanceForPaidDelivery() {
        Handover h = newHandover(DeliveryArrangement.PAID_DELIVERY, new BigDecimal("50.00"));
        assertThat(h.getStatus()).isEqualTo(HandoverStatus.PENDING_FEE_ACCEPTANCE);
    }

    @Test
    void shouldNotAllowProviderConfirmationBeforeFeeAccepted() {
        Handover h = newHandover(DeliveryArrangement.PAID_DELIVERY, new BigDecimal("50.00"));
        when(handoverRepository.findById(any())).thenReturn(Optional.of(h));

        assertThatThrownBy(() -> service.confirmByProvider(h.getId(), providerOrg, 10, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldAllowProviderConfirmationAfterFeeAccepted() {
        Handover h = handoverFor(DeliveryArrangement.PAID_DELIVERY, new BigDecimal("50.00"));
        when(handoverRepository.findById(any())).thenReturn(Optional.of(h));

        service.acceptFee(h.getId(), consumerOrg);
        assertThat(h.getStatus()).isEqualTo(HandoverStatus.PENDING_PROVIDER_CONFIRMATION);
        assertThat(h.getFeeAcceptedAt()).isNotNull();

        service.confirmByProvider(h.getId(), providerOrg, 10, null);
        assertThat(h.getStatus()).isEqualTo(HandoverStatus.PENDING_CONSUMER_CONFIRMATION);
    }

    @Test
    void shouldCompleteWhenQuantitiesMatch() {
        Handover h = handoverFor(DeliveryArrangement.COLLECTION, null);
        DonationRequest req = approvedRequest();
        when(handoverRepository.findById(any())).thenReturn(Optional.of(h));
        when(handoverRepository.findListingIdByHandoverId(any())).thenReturn(Optional.of(UUID.randomUUID()));
        when(donationRequestRepository.findById(any())).thenReturn(Optional.of(req));

        service.confirmByProvider(h.getId(), providerOrg, 10, null);
        service.confirmByConsumer(h.getId(), consumerOrg, 10, null);

        assertThat(h.getStatus()).isEqualTo(HandoverStatus.COMPLETED);
        assertThat(req.getStatus()).isEqualTo(RequestStatus.COMPLETED);
    }

    @Test
    void shouldFlagDiscrepancyWhenQuantitiesDiffer() {
        Handover h = handoverFor(DeliveryArrangement.COLLECTION, null);
        DonationRequest req = approvedRequest();
        when(handoverRepository.findById(any())).thenReturn(Optional.of(h));
        when(handoverRepository.findListingIdByHandoverId(any())).thenReturn(Optional.of(UUID.randomUUID()));
        when(donationRequestRepository.findById(any())).thenReturn(Optional.of(req));

        service.confirmByProvider(h.getId(), providerOrg, 10, null);
        service.confirmByConsumer(h.getId(), consumerOrg, 8, null);

        assertThat(h.getStatus()).isEqualTo(HandoverStatus.DISCREPANCY);
        assertThat(h.getDiscrepancyNote()).contains("10").contains("8");
    }

    @Test
    void shouldNotAllowConsumerToConfirmAsProvider() {
        assertThatThrownBy(() -> service.confirmByProvider(UUID.randomUUID(), consumerOrg, 5, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldNotAllowOtherProviderToConfirm() {
        Handover h = handoverFor(DeliveryArrangement.COLLECTION, null);
        when(handoverRepository.findById(any())).thenReturn(Optional.of(h));
        Organisation otherProvider = approvedOrg(PlatformRole.SERVICE_PROVIDER);

        assertThatThrownBy(() -> service.confirmByProvider(h.getId(), otherProvider, 5, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Organisation approvedOrg(PlatformRole role) {
        Organisation org = new Organisation("Org", null, role, "o@t.com", null, null, null, "CT", "SA");
        org.transitionTo(OrganisationStatus.APPROVED);
        // Entities are not persisted in unit tests, so assign an id for ownership checks
        ReflectionTestUtils.setField(org, "id", UUID.randomUUID());
        return org;
    }

    private Handover newHandover(DeliveryArrangement arrangement, BigDecimal fee) {
        return new Handover(UUID.randomUUID(), UUID.randomUUID(),
                providerOrg.getId(), consumerOrg.getId(), arrangement, fee);
    }

    /** Handover bound to the test orgs (ids are null for non-persisted entities, so match via same refs). */
    private Handover handoverFor(DeliveryArrangement arrangement, BigDecimal fee) {
        return newHandover(arrangement, fee);
    }

    private DonationRequest approvedRequest() {
        DonationRequest r = new DonationRequest(UUID.randomUUID(), consumerOrg.getId(), 10,
                DeliveryArrangement.COLLECTION, null);
        r.approve(10);
        return r;
    }
}
