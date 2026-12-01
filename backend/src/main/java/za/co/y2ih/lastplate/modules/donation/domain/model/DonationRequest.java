package za.co.y2ih.lastplate.modules.donation.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "donation_requests")
public class DonationRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "listing_id", nullable = false)
    private UUID listingId;

    @Column(name = "consumer_organisation_id", nullable = false)
    private UUID consumerOrganisationId;

    @Column(name = "requested_quantity", nullable = false)
    private int requestedQuantity;

    @Column(name = "approved_quantity")
    private Integer approvedQuantity;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "proposed_arrangement", nullable = false)
    private DeliveryArrangement proposedArrangement;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private RequestStatus status;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "cancellation_reason", columnDefinition = "TEXT")
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DonationRequest() {}

    public DonationRequest(UUID listingId, UUID consumerOrganisationId,
                            int requestedQuantity, DeliveryArrangement proposedArrangement,
                            String notes) {
        this.listingId = listingId;
        this.consumerOrganisationId = consumerOrganisationId;
        this.requestedQuantity = requestedQuantity;
        this.proposedArrangement = proposedArrangement != null ? proposedArrangement : DeliveryArrangement.COLLECTION;
        this.notes = notes;
        this.status = RequestStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public UUID getListingId() { return listingId; }
    public UUID getConsumerOrganisationId() { return consumerOrganisationId; }
    public int getRequestedQuantity() { return requestedQuantity; }
    public Integer getApprovedQuantity() { return approvedQuantity; }
    public DeliveryArrangement getProposedArrangement() { return proposedArrangement; }
    public String getNotes() { return notes; }
    public RequestStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }
    public String getCancellationReason() { return cancellationReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // ── Business methods ─────────────────────────────────────────────────

    public void approve(int approvedQuantity) {
        if (this.status != RequestStatus.PENDING) {
            throw new IllegalStateException("Only PENDING requests can be approved");
        }
        this.approvedQuantity = approvedQuantity;
        this.status = RequestStatus.APPROVED;
        this.updatedAt = Instant.now();
    }

    public void reject(String reason) {
        if (this.status != RequestStatus.PENDING) {
            throw new IllegalStateException("Only PENDING requests can be rejected");
        }
        this.rejectionReason = reason;
        this.status = RequestStatus.REJECTED;
        this.updatedAt = Instant.now();
    }

    public void cancel(String reason) {
        if (this.status != RequestStatus.PENDING && this.status != RequestStatus.APPROVED) {
            throw new IllegalStateException("Only PENDING or APPROVED requests can be cancelled");
        }
        this.cancellationReason = reason;
        this.status = RequestStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    public void markCompleted() {
        if (this.status != RequestStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED requests can be completed");
        }
        this.status = RequestStatus.COMPLETED;
        this.updatedAt = Instant.now();
    }

    public boolean isApproved() { return this.status == RequestStatus.APPROVED; }
    public boolean wasApproved() {
        return this.status == RequestStatus.APPROVED || this.status == RequestStatus.COMPLETED;
    }
}
