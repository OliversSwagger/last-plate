package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public class CreateFoodListingRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255)
    private String title;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "Food category is required")
    private FoodCategory category;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    private Integer quantityAvailable;

    @NotBlank(message = "Unit of measurement is required")
    @Size(max = 50)
    private String unitOfMeasurement;

    private LocalDate preparationDate;
    private LocalDate useByDate;
    private String storageRequirements;
    private String allergens;

    @NotNull(message = "Collection deadline is required")
    @Future(message = "Collection deadline must be in the future")
    private Instant collectionDeadline;

    @NotBlank(message = "City is required")
    private String locationCity;

    private String locationCountry;
    private String exactAddress;

    private DeliveryArrangement deliveryArrangement;
    private BigDecimal deliveryFeeRands;

    /**
     * Confirmed collection position, supplied only after the provider picked a geocoded candidate.
     * Both or neither. The backend never geocodes while saving a listing.
     */
    @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
    @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
    private Double latitude;

    @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
    @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
    private Double longitude;

    // Getters and setters
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public FoodCategory getCategory() { return category; }
    public void setCategory(FoodCategory category) { this.category = category; }
    public Integer getQuantityAvailable() { return quantityAvailable; }
    public void setQuantityAvailable(Integer quantityAvailable) { this.quantityAvailable = quantityAvailable; }
    public String getUnitOfMeasurement() { return unitOfMeasurement; }
    public void setUnitOfMeasurement(String unitOfMeasurement) { this.unitOfMeasurement = unitOfMeasurement; }
    public LocalDate getPreparationDate() { return preparationDate; }
    public void setPreparationDate(LocalDate preparationDate) { this.preparationDate = preparationDate; }
    public LocalDate getUseByDate() { return useByDate; }
    public void setUseByDate(LocalDate useByDate) { this.useByDate = useByDate; }
    public String getStorageRequirements() { return storageRequirements; }
    public void setStorageRequirements(String storageRequirements) { this.storageRequirements = storageRequirements; }
    public String getAllergens() { return allergens; }
    public void setAllergens(String allergens) { this.allergens = allergens; }
    public Instant getCollectionDeadline() { return collectionDeadline; }
    public void setCollectionDeadline(Instant collectionDeadline) { this.collectionDeadline = collectionDeadline; }
    public String getLocationCity() { return locationCity; }
    public void setLocationCity(String locationCity) { this.locationCity = locationCity; }
    public String getLocationCountry() { return locationCountry; }
    public void setLocationCountry(String locationCountry) { this.locationCountry = locationCountry; }
    public String getExactAddress() { return exactAddress; }
    public void setExactAddress(String exactAddress) { this.exactAddress = exactAddress; }
    public DeliveryArrangement getDeliveryArrangement() { return deliveryArrangement; }
    public void setDeliveryArrangement(DeliveryArrangement deliveryArrangement) { this.deliveryArrangement = deliveryArrangement; }
    public BigDecimal getDeliveryFeeRands() { return deliveryFeeRands; }
    public void setDeliveryFeeRands(BigDecimal deliveryFeeRands) { this.deliveryFeeRands = deliveryFeeRands; }
}
