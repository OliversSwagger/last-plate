package za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;

import java.util.UUID;

public class CreateDonationRequestRequest {

    @NotNull(message = "Listing ID is required")
    private UUID listingId;

    @NotNull(message = "Requested quantity is required")
    @Min(value = 1, message = "Requested quantity must be at least 1")
    private Integer requestedQuantity;

    private DeliveryArrangement proposedArrangement;
    private String notes;

    public UUID getListingId() { return listingId; }
    public void setListingId(UUID listingId) { this.listingId = listingId; }
    public Integer getRequestedQuantity() { return requestedQuantity; }
    public void setRequestedQuantity(Integer requestedQuantity) { this.requestedQuantity = requestedQuantity; }
    public DeliveryArrangement getProposedArrangement() { return proposedArrangement; }
    public void setProposedArrangement(DeliveryArrangement proposedArrangement) { this.proposedArrangement = proposedArrangement; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
