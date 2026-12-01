package za.co.y2ih.lastplate.modules.foodlisting.domain.model;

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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "food_listings")
public class FoodListing {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organisation_id", nullable = false)
    private UUID organisationId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "category", nullable = false)
    private FoodCategory category;

    @Column(name = "quantity_available", nullable = false)
    private int quantityAvailable;

    @Column(name = "quantity_reserved", nullable = false)
    private int quantityReserved;

    @Column(name = "unit_of_measurement", nullable = false)
    private String unitOfMeasurement;

    @Column(name = "preparation_date")
    private LocalDate preparationDate;

    @Column(name = "use_by_date")
    private LocalDate useByDate;

    @Column(name = "storage_requirements", columnDefinition = "TEXT")
    private String storageRequirements;

    @Column(name = "allergens", columnDefinition = "TEXT")
    private String allergens;

    @Column(name = "collection_deadline", nullable = false)
    private Instant collectionDeadline;

    @Column(name = "location_city", nullable = false)
    private String locationCity;

    @Column(name = "location_country", nullable = false)
    private String locationCountry;

    @Column(name = "exact_address", columnDefinition = "TEXT")
    private String exactAddress;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "delivery_arrangement", nullable = false)
    private DeliveryArrangement deliveryArrangement;

    @Column(name = "delivery_fee_rands", precision = 10, scale = 2)
    private BigDecimal deliveryFeeRands;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "status", nullable = false)
    private ListingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FoodListing() {}

    public FoodListing(UUID organisationId, String title, String description,
                       FoodCategory category, int quantityAvailable, String unitOfMeasurement,
                       LocalDate preparationDate, LocalDate useByDate,
                       String storageRequirements, String allergens,
                       Instant collectionDeadline, String locationCity, String locationCountry,
                       String exactAddress, DeliveryArrangement deliveryArrangement,
                       BigDecimal deliveryFeeRands) {
        this.organisationId = organisationId;
        this.title = title;
        this.description = description;
        this.category = category;
        this.quantityAvailable = quantityAvailable;
        this.quantityReserved = 0;
        this.unitOfMeasurement = unitOfMeasurement;
        this.preparationDate = preparationDate;
        this.useByDate = useByDate;
        this.storageRequirements = storageRequirements;
        this.allergens = allergens;
        this.collectionDeadline = collectionDeadline;
        this.locationCity = locationCity;
        this.locationCountry = locationCountry;
        this.exactAddress = exactAddress;
        this.deliveryArrangement = deliveryArrangement;
        this.deliveryFeeRands = deliveryFeeRands;
        this.status = ListingStatus.DRAFT;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    // ── Getters ──────────────────────────────────────────────────────────

    public UUID getId() { return id; }
    public UUID getOrganisationId() { return organisationId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public FoodCategory getCategory() { return category; }
    public int getQuantityAvailable() { return quantityAvailable; }
    public int getQuantityReserved() { return quantityReserved; }
    public int getQuantityRemaining() { return quantityAvailable - quantityReserved; }
    public String getUnitOfMeasurement() { return unitOfMeasurement; }
    public LocalDate getPreparationDate() { return preparationDate; }
    public LocalDate getUseByDate() { return useByDate; }
    public String getStorageRequirements() { return storageRequirements; }
    public String getAllergens() { return allergens; }
    public Instant getCollectionDeadline() { return collectionDeadline; }
    public String getLocationCity() { return locationCity; }
    public String getLocationCountry() { return locationCountry; }
    public String getExactAddress() { return exactAddress; }
    public DeliveryArrangement getDeliveryArrangement() { return deliveryArrangement; }
    public BigDecimal getDeliveryFeeRands() { return deliveryFeeRands; }
    public ListingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // ── Business methods ─────────────────────────────────────────────────

    public void publish() {
        if (this.status != ListingStatus.DRAFT) {
            throw new IllegalStateException("Only DRAFT listings can be published");
        }
        this.status = ListingStatus.AVAILABLE;
        this.updatedAt = Instant.now();
    }

    public void withdraw() {
        if (this.status != ListingStatus.AVAILABLE) {
            throw new IllegalStateException("Only AVAILABLE listings can be withdrawn");
        }
        if (this.quantityReserved > 0) {
            throw new IllegalStateException(
                    "Cannot withdraw a listing with reserved quantities. Cancel approved requests first.");
        }
        this.status = ListingStatus.WITHDRAWN;
        this.updatedAt = Instant.now();
    }

    public void markExpired() {
        if (this.status == ListingStatus.AVAILABLE) {
            this.status = ListingStatus.EXPIRED;
            this.updatedAt = Instant.now();
        }
    }

    public boolean isExpired() {
        return Instant.now().isAfter(this.collectionDeadline);
    }

    public boolean isRequestable() {
        return this.status == ListingStatus.AVAILABLE
                && !isExpired()
                && getQuantityRemaining() > 0;
    }

    public void updateDetails(String title, String description, FoodCategory category,
                               int quantityAvailable, String unitOfMeasurement,
                               LocalDate preparationDate, LocalDate useByDate,
                               String storageRequirements, String allergens,
                               Instant collectionDeadline, String locationCity,
                               String locationCountry, String exactAddress,
                               DeliveryArrangement deliveryArrangement, BigDecimal deliveryFeeRands) {
        // An edit must never take the total below what approved requests already hold
        if (quantityAvailable < this.quantityReserved) {
            throw new IllegalStateException("Quantity cannot be lower than the quantity already reserved ("
                    + this.quantityReserved + ")");
        }
        this.title = title;
        this.description = description;
        this.category = category;
        this.quantityAvailable = quantityAvailable;
        this.unitOfMeasurement = unitOfMeasurement;
        this.preparationDate = preparationDate;
        this.useByDate = useByDate;
        this.storageRequirements = storageRequirements;
        this.allergens = allergens;
        this.collectionDeadline = collectionDeadline;
        this.locationCity = locationCity;
        this.locationCountry = locationCountry;
        this.exactAddress = exactAddress;
        this.deliveryArrangement = deliveryArrangement;
        this.deliveryFeeRands = deliveryFeeRands;
        // Keep the status consistent with the new total (e.g. quantity raised on a fully reserved listing)
        if (this.status == ListingStatus.AVAILABLE && getQuantityRemaining() == 0) {
            this.status = ListingStatus.FULLY_RESERVED;
        } else if (this.status == ListingStatus.FULLY_RESERVED && getQuantityRemaining() > 0) {
            this.status = ListingStatus.AVAILABLE;
        }
        this.updatedAt = Instant.now();
    }

    public void reserveQuantity(int amount) {
        if (amount > getQuantityRemaining()) {
            throw new IllegalStateException("Insufficient quantity available");
        }
        this.quantityReserved += amount;
        if (this.quantityReserved >= this.quantityAvailable) {
            this.status = ListingStatus.FULLY_RESERVED;
        }
        this.updatedAt = Instant.now();
    }

    public void releaseQuantity(int amount) {
        this.quantityReserved = Math.max(0, this.quantityReserved - amount);
        if (this.status == ListingStatus.FULLY_RESERVED) {
            this.status = ListingStatus.AVAILABLE;
        }
        this.updatedAt = Instant.now();
    }
}
