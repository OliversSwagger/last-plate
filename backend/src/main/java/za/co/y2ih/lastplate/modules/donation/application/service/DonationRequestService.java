package za.co.y2ih.lastplate.modules.donation.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.infrastructure.email.NotificationRequestedEvent;
import za.co.y2ih.lastplate.modules.donation.domain.exception.DonationRequestNotFoundException;
import za.co.y2ih.lastplate.modules.donation.domain.exception.DuplicateRequestException;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto.CreateDonationRequestRequest;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.FoodListingNotFoundException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.handover.application.service.HandoverService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.util.List;
import java.util.UUID;

@Service
public class DonationRequestService {

    private static final Logger log = LoggerFactory.getLogger(DonationRequestService.class);

    private final DonationRequestRepository requestRepository;
    private final FoodListingRepository listingRepository;
    private final HandoverService handoverService;
    private final ApplicationEventPublisher eventPublisher;

    public DonationRequestService(DonationRequestRepository requestRepository,
                                   FoodListingRepository listingRepository,
                                   @Lazy HandoverService handoverService,
                                   ApplicationEventPublisher eventPublisher) {
        this.requestRepository = requestRepository;
        this.listingRepository = listingRepository;
        this.handoverService = handoverService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Submits a donation request from an approved Service Consumer.
     */
    @Transactional
    public DonationRequest submitRequest(Organisation consumerOrg, CreateDonationRequestRequest req) {
        requireApprovedConsumer(consumerOrg);

        FoodListing listing = listingRepository.findById(req.getListingId())
                .orElseThrow(() -> new FoodListingNotFoundException(req.getListingId()));

        if (!listing.isRequestable()) {
            throw new IllegalStateException(
                    "This listing is not available for requests (status: " + listing.getStatus() + ")");
        }
        if (req.getRequestedQuantity() > listing.getQuantityRemaining()) {
            throw new IllegalStateException(
                    "Requested quantity (" + req.getRequestedQuantity() +
                    ") exceeds available quantity (" + listing.getQuantityRemaining() + ")");
        }

        boolean duplicateExists = requestRepository
                .existsByListingIdAndConsumerOrganisationIdAndStatusIn(
                        req.getListingId(), consumerOrg.getId(),
                        List.of(RequestStatus.PENDING, RequestStatus.APPROVED));
        if (duplicateExists) {
            throw new DuplicateRequestException();
        }

        DonationRequest request = new DonationRequest(
                req.getListingId(),
                consumerOrg.getId(),
                req.getRequestedQuantity(),
                req.getProposedArrangement(),
                req.getNotes()
        );

        try {
            requestRepository.save(request);
        } catch (DataIntegrityViolationException e) {
            // Unique constraint on (listing_id, consumer_org_id) for active requests
            throw new DuplicateRequestException();
        }

        log.info("Donation request {} submitted by org {} for listing {}",
                request.getId(), consumerOrg.getId(), req.getListingId());
        notify(listing.getOrganisationId(), "REQUEST_SUBMITTED", "New donation request received",
                "A new request for " + request.getRequestedQuantity() + " " + listing.getUnitOfMeasurement()
                        + " of \"" + listing.getTitle() + "\" is waiting for your decision.");
        return request;
    }

    /**
     * Approves a donation request with pessimistic locking on the listing.
     * Quantity reservation and status change occur in one transaction.
     */
    @Transactional
    public DonationRequest approveRequest(UUID requestId, Organisation providerOrg) {
        requireApprovedProvider(providerOrg);

        // Lock the listing row first, then read the request, so the request state seen below
        // cannot be stale (a concurrent cancel or approval of this request has already committed).
        FoodListing listing = lockListingOfRequest(requestId);
        DonationRequest request = getRequest(requestId);

        requireListingOwnedBy(listing, providerOrg);

        if (request.getRequestedQuantity() > listing.getQuantityRemaining()) {
            throw new IllegalStateException(
                    "Insufficient quantity: " + listing.getQuantityRemaining() +
                    " remaining, " + request.getRequestedQuantity() + " requested");
        }

        // A withdrawn or expired listing can no longer be reserved against. Checked after the
        // quantity rule so a fully reserved listing still reports "Insufficient quantity".
        if (listing.getStatus() != ListingStatus.AVAILABLE) {
            throw new IllegalStateException(
                    "This listing is no longer available (status: " + listing.getStatus() + ")");
        }

        // Reserve quantity on the listing and approve the request atomically
        listing.reserveQuantity(request.getRequestedQuantity());
        request.approve(request.getRequestedQuantity());

        // Create handover record for this approved request
        handoverService.createForApprovedRequest(request, listing);

        log.info("Request {} approved by provider org {}", requestId, providerOrg.getId());
        // The collection address is deliberately not included in the email.
        notify(request.getConsumerOrganisationId(), "REQUEST_APPROVED", "Your donation request was approved",
                "Your request for \"" + listing.getTitle() + "\" was approved. "
                        + "Sign in to Last Plate to see the collection details.");
        return request;
    }

    /**
     * Rejects a pending donation request.
     */
    @Transactional
    public DonationRequest rejectRequest(UUID requestId, Organisation providerOrg, String reason) {
        requireApprovedProvider(providerOrg);

        // Same lock order as approve and cancel: an approval of this request may be running,
        // and rejecting on a stale PENDING status would leave quantity reserved on a rejected request.
        FoodListing listing = lockListingOfRequest(requestId);
        DonationRequest request = getRequest(requestId);

        requireListingOwnedBy(listing, providerOrg);
        request.reject(reason);

        log.info("Request {} rejected by provider org {}", requestId, providerOrg.getId());
        notify(request.getConsumerOrganisationId(), "REQUEST_REJECTED", "Your donation request was declined",
                "Your request for \"" + listing.getTitle() + "\" was declined by the provider."
                        + (reason == null || reason.isBlank() ? "" : " Reason: " + reason));
        return request;
    }

    /**
     * Cancels a request (consumer only).
     * If the request was APPROVED, releases the reserved quantity.
     */
    @Transactional
    public DonationRequest cancelRequest(UUID requestId, Organisation consumerOrg, String reason) {
        requireApprovedConsumer(consumerOrg);

        // Lock the listing before reading the request. This serialises cancel against approve,
        // reject and other cancels on the same listing, so the status check below sees committed
        // state and a request can release its quantity only once.
        FoodListing listing = lockListingOfRequest(requestId);
        DonationRequest request = getRequest(requestId);

        if (!request.getConsumerOrganisationId().equals(consumerOrg.getId())) {
            throw new AccessDeniedException("You can only cancel your own requests");
        }

        boolean wasApproved = request.getStatus() == RequestStatus.APPROVED;
        request.cancel(reason);

        if (wasApproved) {
            listing.releaseQuantity(request.getApprovedQuantity());
            log.info("Request {} cancelled; {} units released on listing {}",
                    requestId, request.getApprovedQuantity(), request.getListingId());
            notify(listing.getOrganisationId(), "REQUEST_CANCELLED", "An approved request was cancelled",
                    "The approved request for \"" + listing.getTitle()
                            + "\" was cancelled by the recipient. The reserved quantity is available again.");
        }

        return request;
    }

    @Transactional(readOnly = true)
    public List<DonationRequest> getMyRequests(Organisation consumerOrg) {
        return requestRepository.findByConsumerOrganisationIdOrderByCreatedAtDesc(consumerOrg.getId());
    }

    @Transactional(readOnly = true)
    public List<DonationRequest> getIncomingRequests(UUID listingId, Organisation providerOrg) {
        FoodListing listing = listingRepository.findById(listingId)
                .orElseThrow(() -> new FoodListingNotFoundException(listingId));
        requireListingOwnedBy(listing, providerOrg);
        return requestRepository.findByListingIdOrderByCreatedAtDesc(listingId);
    }

    @Transactional(readOnly = true)
    public DonationRequest getRequestById(UUID id) {
        return getRequest(id);
    }

    @Transactional(readOnly = true)
    public FoodListing getListingForRequest(DonationRequest request) {
        return listingRepository.findById(request.getListingId())
                .orElseThrow(() -> new FoodListingNotFoundException(request.getListingId()));
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private void notify(UUID organisationId, String type, String subject, String body) {
        eventPublisher.publishEvent(new NotificationRequestedEvent(organisationId, type, subject, body));
    }

    /**
     * Locks the listing row that the request belongs to. The listing id is read as a plain
     * column value so that the request entity is not loaded into the persistence context
     * before the lock is held; callers must load the request only after this returns.
     */
    private FoodListing lockListingOfRequest(UUID requestId) {
        UUID listingId = requestRepository.findListingIdByRequestId(requestId)
                .orElseThrow(() -> new DonationRequestNotFoundException(requestId));
        return requestRepository.findListingForUpdate(listingId)
                .orElseThrow(() -> new FoodListingNotFoundException(listingId));
    }

    private DonationRequest getRequest(UUID id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new DonationRequestNotFoundException(id));
    }

    private void requireApprovedConsumer(Organisation org) {
        if (org.getPlatformRole() != PlatformRole.SERVICE_CONSUMER) {
            throw new AccessDeniedException("Only Service Consumer organisations can request donations");
        }
        if (org.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Organisation must be approved to request donations");
        }
    }

    private void requireApprovedProvider(Organisation org) {
        if (org.getPlatformRole() != PlatformRole.SERVICE_PROVIDER) {
            throw new AccessDeniedException("Only Service Provider organisations can manage donation requests");
        }
        if (org.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Organisation must be approved");
        }
    }

    private void requireListingOwnedBy(FoodListing listing, Organisation org) {
        if (!listing.getOrganisationId().equals(org.getId())) {
            throw new AccessDeniedException("This listing does not belong to your organisation");
        }
    }
}
