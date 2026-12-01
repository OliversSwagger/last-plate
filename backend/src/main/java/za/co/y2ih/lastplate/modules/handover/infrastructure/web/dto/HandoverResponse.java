package za.co.y2ih.lastplate.modules.handover.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.handover.domain.model.Handover;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record HandoverResponse(
        UUID id,
        UUID donationRequestId,
        UUID listingId,
        UUID providerOrganisationId,
        UUID consumerOrganisationId,
        DeliveryArrangement agreedArrangement,
        BigDecimal agreedDeliveryFeeRands,
        Instant feeAcceptedAt,
        Integer actualQuantityHandedOver,
        Instant providerConfirmedAt,
        String providerNotes,
        Integer actualQuantityReceived,
        Instant consumerConfirmedAt,
        String consumerNotes,
        HandoverStatus status,
        String discrepancyNote,
        Instant completedAt,
        Instant createdAt
) {
    public static HandoverResponse from(Handover h) {
        return new HandoverResponse(
                h.getId(), h.getDonationRequestId(), h.getListingId(),
                h.getProviderOrganisationId(), h.getConsumerOrganisationId(),
                h.getAgreedArrangement(), h.getAgreedDeliveryFeeRands(),
                h.getFeeAcceptedAt(),
                h.getActualQuantityHandedOver(), h.getProviderConfirmedAt(), h.getProviderNotes(),
                h.getActualQuantityReceived(), h.getConsumerConfirmedAt(), h.getConsumerNotes(),
                h.getStatus(), h.getDiscrepancyNote(), h.getCompletedAt(), h.getCreatedAt()
        );
    }
}
