package za.co.y2ih.lastplate.modules.handover.domain.model;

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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "handovers")
public class Handover {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "donation_request_id", nullable = false, unique = true)
    private UUID donationRequestId;

    @Column(name = "listing_id", nullable = false)
    private UUID listingId;

    @Column(name = "provider_organisation_id", nullable = false)
    private UUID providerOrganisationId;

    @Column(name = "consumer_organisation_id", nullable = false)
    private UUID consumerOrganisationId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "agreed_arrangement", nullable = false)
    private DeliveryArrangement agreedArrangement;

    @Column(name = "agreed_delivery_fee_rands", precision = 10, scale = 2)
    private BigDecimal agreedDeliveryFeeRands;

    @Column(name = "fee_accepted_at")
    private Instant feeAcceptedAt;

    @Column(name = "actual_quantity_handed_over")
    private Integer actualQuantityHandedOver;

    @Column(name = "provider_confirmed_at")
    private Instant providerConfirmedAt;

    @Column(name = "provider_notes", columnDefinition = "TEXT")
    private String providerNotes;

    @Column(name = "actual_quantity_received")
    private Integer actualQuantityReceived;

    @Column(name = "consumer_confirmed_at")
    private Instant consumerConfirmedAt;

    @Column(name = "consumer_notes", columnDefinition = "TEXT")
    private String consumerNotes;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private HandoverStatus status;

    @Column(name = "discrepancy_note", columnDefinition = "TEXT")
    private String discrepancyNote;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Handover() {}

    public Handover(UUID donationRequestId, UUID listingId,
                    UUID providerOrganisationId, UUID consumerOrganisationId,
                    DeliveryArrangement agreedArrangement, BigDecimal agreedDeliveryFeeRands) {
        this.donationRequestId = donationRequestId;
        this.listingId = listingId;
        this.providerOrganisationId = providerOrganisationId;
        this.consumerOrganisationId = consumerOrganisationId;
        this.agreedArrangement = agreedArrangement;
        this.agreedDeliveryFeeRands = agreedDeliveryFeeRands;
        // If paid delivery, consumer must accept fee first
        this.status = (agreedArrangement == DeliveryArrangement.PAID_DELIVERY && agreedDeliveryFeeRands != null)
                ? HandoverStatus.PENDING_FEE_ACCEPTANCE
                : HandoverStatus.PENDING_PROVIDER_CONFIRMATION;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public UUID getDonationRequestId() { return donationRequestId; }
    public UUID getListingId() { return listingId; }
    public UUID getProviderOrganisationId() { return providerOrganisationId; }
    public UUID getConsumerOrganisationId() { return consumerOrganisationId; }
    public DeliveryArrangement getAgreedArrangement() { return agreedArrangement; }
    public BigDecimal getAgreedDeliveryFeeRands() { return agreedDeliveryFeeRands; }
    public Instant getFeeAcceptedAt() { return feeAcceptedAt; }
    public Integer getActualQuantityHandedOver() { return actualQuantityHandedOver; }
    public Instant getProviderConfirmedAt() { return providerConfirmedAt; }
    public String getProviderNotes() { return providerNotes; }
    public Integer getActualQuantityReceived() { return actualQuantityReceived; }
    public Instant getConsumerConfirmedAt() { return consumerConfirmedAt; }
    public String getConsumerNotes() { return consumerNotes; }
    public HandoverStatus getStatus() { return status; }
    public String getDiscrepancyNote() { return discrepancyNote; }
    public Instant getCompletedAt() { return completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // ── Business methods ─────────────────────────────────────────────────

    public void acceptFee() {
        if (this.status != HandoverStatus.PENDING_FEE_ACCEPTANCE) {
            throw new IllegalStateException("Fee has already been accepted or is not required");
        }
        this.feeAcceptedAt = Instant.now();
        this.status = HandoverStatus.PENDING_PROVIDER_CONFIRMATION;
        this.updatedAt = Instant.now();
    }

    public void confirmByProvider(int actualQuantity, String notes) {
        if (this.status != HandoverStatus.PENDING_PROVIDER_CONFIRMATION) {
            throw new IllegalStateException("Handover is not awaiting provider confirmation");
        }
        this.actualQuantityHandedOver = actualQuantity;
        this.providerNotes = notes;
        this.providerConfirmedAt = Instant.now();
        this.status = HandoverStatus.PENDING_CONSUMER_CONFIRMATION;
        this.updatedAt = Instant.now();
    }

    public void confirmByConsumer(int actualQuantity, String notes) {
        if (this.status != HandoverStatus.PENDING_CONSUMER_CONFIRMATION) {
            throw new IllegalStateException("Handover is not awaiting consumer confirmation");
        }
        this.actualQuantityReceived = actualQuantity;
        this.consumerNotes = notes;
        this.consumerConfirmedAt = Instant.now();
        this.completedAt = Instant.now();
        this.updatedAt = Instant.now();

        if (!this.actualQuantityHandedOver.equals(this.actualQuantityReceived)) {
            this.status = HandoverStatus.DISCREPANCY;
            this.discrepancyNote = "Provider handed over " + actualQuantityHandedOver
                    + "; consumer received " + actualQuantityReceived + ".";
        } else {
            this.status = HandoverStatus.COMPLETED;
        }
    }

    public boolean isComplete() {
        return this.status == HandoverStatus.COMPLETED || this.status == HandoverStatus.DISCREPANCY;
    }
}
