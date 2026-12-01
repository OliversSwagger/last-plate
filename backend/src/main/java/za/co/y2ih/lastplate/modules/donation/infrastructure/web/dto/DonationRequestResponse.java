package za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;

import java.time.Instant;
import java.util.UUID;

/**
 * Donation request response.
 * exactAddress is included only when status is APPROVED.
 */
public record DonationRequestResponse(
        UUID id,
        UUID listingId,
        String listingTitle,
        UUID consumerOrganisationId,
        int requestedQuantity,
        Integer approvedQuantity,
        DeliveryArrangement proposedArrangement,
        String notes,
        RequestStatus status,
        String rejectionReason,
        String cancellationReason,
        // Only populated for APPROVED requests
        String exactAddress,
        Instant createdAt,
        Instant updatedAt
) {
    public static DonationRequestResponse from(DonationRequest request, FoodListing listing) {
        String exactAddress = request.isApproved() ? listing.getExactAddress() : null;
        return new DonationRequestResponse(
                request.getId(),
                request.getListingId(),
                listing.getTitle(),
                request.getConsumerOrganisationId(),
                request.getRequestedQuantity(),
                request.getApprovedQuantity(),
                request.getProposedArrangement(),
                request.getNotes(),
                request.getStatus(),
                request.getRejectionReason(),
                request.getCancellationReason(),
                exactAddress,
                request.getCreatedAt(),
                request.getUpdatedAt()
        );
    }
}
