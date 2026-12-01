package za.co.y2ih.lastplate.modules.handover.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.infrastructure.email.NotificationRequestedEvent;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.handover.domain.exception.HandoverNotFoundException;
import za.co.y2ih.lastplate.modules.handover.domain.model.Handover;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;
import za.co.y2ih.lastplate.modules.handover.infrastructure.persistence.HandoverRepository;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.util.List;
import java.util.UUID;

@Service
public class HandoverService {

    private static final Logger log = LoggerFactory.getLogger(HandoverService.class);

    private final HandoverRepository handoverRepository;
    private final DonationRequestRepository donationRequestRepository;
    private final FoodListingRepository foodListingRepository;
    private final ApplicationEventPublisher eventPublisher;

    public HandoverService(HandoverRepository handoverRepository,
                           DonationRequestRepository donationRequestRepository,
                           FoodListingRepository foodListingRepository,
                           ApplicationEventPublisher eventPublisher) {
        this.handoverRepository = handoverRepository;
        this.donationRequestRepository = donationRequestRepository;
        this.foodListingRepository = foodListingRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Creates a handover record when a donation request is approved.
     * Called from DonationRequestService.approveRequest.
     */
    @Transactional
    public Handover createForApprovedRequest(DonationRequest request, FoodListing listing) {
        Handover handover = new Handover(
                request.getId(),
                listing.getId(),
                listing.getOrganisationId(),
                request.getConsumerOrganisationId(),
                listing.getDeliveryArrangement(),
                listing.getDeliveryFeeRands()
        );
        handoverRepository.save(handover);
        log.info("Handover {} created for donation request {}", handover.getId(), request.getId());
        return handover;
    }

    /** Consumer accepts the delivery fee — required before provider can confirm. */
    @Transactional
    public Handover acceptFee(UUID handoverId, Organisation consumerOrg) {
        requireApprovedConsumer(consumerOrg);
        Handover handover = getHandover(handoverId);
        requireConsumerOwns(handover, consumerOrg);
        handover.acceptFee();
        log.info("Fee accepted on handover {} by consumer org {}", handoverId, consumerOrg.getId());
        return handover;
    }

    /** Provider confirms handover with actual quantity handed over. */
    @Transactional
    public Handover confirmByProvider(UUID handoverId, Organisation providerOrg,
                                      int actualQuantity, String notes) {
        requireApprovedProvider(providerOrg);
        Handover handover = getHandover(handoverId);
        requireProviderOwns(handover, providerOrg);
        handover.confirmByProvider(actualQuantity, notes);
        log.info("Provider confirmed handover {} with quantity {}", handoverId, actualQuantity);
        notify(handover.getConsumerOrganisationId(), "HANDOVER_PROVIDER_CONFIRMED",
                "The provider confirmed the handover",
                "The provider has confirmed the handover. Please confirm the quantity you received.");
        return handover;
    }

    /** Consumer confirms receipt with actual quantity received. Completes or flags discrepancy. */
    @Transactional
    public Handover confirmByConsumer(UUID handoverId, Organisation consumerOrg,
                                      int actualQuantity, String notes) {
        requireApprovedConsumer(consumerOrg);
        // Take the listing lock used by approve, reject and cancel before reading the handover and
        // request. Completing the donation must not interleave with a cancellation that releases
        // the same quantity.
        lockListingOfHandover(handoverId);
        Handover handover = getHandover(handoverId);
        requireConsumerOwns(handover, consumerOrg);
        handover.confirmByConsumer(actualQuantity, notes);

        if (handover.isComplete()) {
            // Mark the donation request as COMPLETED
            donationRequestRepository.findById(handover.getDonationRequestId())
                    .ifPresent(req -> {
                        req.markCompleted();
                        log.info("Donation request {} marked COMPLETED via handover {}", req.getId(), handoverId);
                    });
            String outcome = handover.getStatus() == HandoverStatus.DISCREPANCY
                    ? "The handover was completed, but the confirmed quantities differ and may be reviewed."
                    : "The handover was completed and confirmed by both parties.";
            notify(handover.getProviderOrganisationId(), "HANDOVER_COMPLETED", "Handover completed", outcome);
            notify(handover.getConsumerOrganisationId(), "HANDOVER_COMPLETED", "Handover completed", outcome);
        }
        return handover;
    }

    /** Administrator view of handovers whose confirmed quantities differ. */
    @Transactional(readOnly = true)
    public List<Handover> getDiscrepancies(User admin) {
        if (!admin.isAdmin()) {
            throw new AccessDeniedException("Administrator access required");
        }
        return handoverRepository.findByStatusOrderByCreatedAtDesc(HandoverStatus.DISCREPANCY);
    }

    @Transactional(readOnly = true)
    public Handover getById(UUID id) {
        return getHandover(id);
    }

    @Transactional(readOnly = true)
    public Handover getByDonationRequestId(UUID donationRequestId) {
        return handoverRepository.findByDonationRequestId(donationRequestId)
                .orElseThrow(() -> new HandoverNotFoundException(
                        "No handover found for request: " + donationRequestId));
    }

    @Transactional(readOnly = true)
    public List<Handover> getMyHandovers(Organisation org) {
        if (org.getPlatformRole() == PlatformRole.SERVICE_PROVIDER) {
            return handoverRepository.findByProviderOrganisationIdOrderByCreatedAtDesc(org.getId());
        }
        return handoverRepository.findByConsumerOrganisationIdOrderByCreatedAtDesc(org.getId());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private void notify(UUID organisationId, String type, String subject, String body) {
        eventPublisher.publishEvent(new NotificationRequestedEvent(organisationId, type, subject, body));
    }

    private void lockListingOfHandover(UUID handoverId) {
        UUID listingId = handoverRepository.findListingIdByHandoverId(handoverId)
                .orElseThrow(() -> new HandoverNotFoundException(handoverId));
        donationRequestRepository.findListingForUpdate(listingId);
    }

    private Handover getHandover(UUID id) {
        return handoverRepository.findById(id)
                .orElseThrow(() -> new HandoverNotFoundException(id));
    }

    private void requireApprovedProvider(Organisation org) {
        if (org.getPlatformRole() != PlatformRole.SERVICE_PROVIDER
                || org.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Approved Service Provider required");
        }
    }

    private void requireApprovedConsumer(Organisation org) {
        if (org.getPlatformRole() != PlatformRole.SERVICE_CONSUMER
                || org.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Approved Service Consumer required");
        }
    }

    private void requireProviderOwns(Handover handover, Organisation org) {
        if (!handover.getProviderOrganisationId().equals(org.getId())) {
            throw new AccessDeniedException("This handover does not belong to your organisation");
        }
    }

    private void requireConsumerOwns(Handover handover, Organisation org) {
        if (!handover.getConsumerOrganisationId().equals(org.getId())) {
            throw new AccessDeniedException("This handover does not belong to your organisation");
        }
    }
}
