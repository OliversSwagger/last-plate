package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Public food listing response.
 * exactAddress is intentionally excluded — it is never exposed in this response.
 * It is only provided to authorised recipients after request approval (Spec 05).
 */
public record FoodListingResponse(
        UUID id,
        UUID organisationId,
        String title,
        String description,
        FoodCategory category,
        int quantityAvailable,
        int quantityReserved,
        int quantityRemaining,
        String unitOfMeasurement,
        LocalDate preparationDate,
        LocalDate useByDate,
        String storageRequirements,
        String allergens,
        Instant collectionDeadline,
        String locationCity,
        String locationCountry,
        DeliveryArrangement deliveryArrangement,
        BigDecimal deliveryFeeRands,
        ListingStatus status,
        boolean requestable,
        Instant createdAt,
        Instant updatedAt,
        /**
         * Whether a collection location has been confirmed. Only set on the owning provider's
         * responses; {@code null} on public views. The coordinates themselves are never returned.
         */
        Boolean locationConfirmed
) {
    public static FoodListingResponse from(FoodListing listing) {
        return from(listing, null);
    }

    public static FoodListingResponse from(FoodListing listing, Boolean locationConfirmed) {
        return new FoodListingResponse(
                listing.getId(),
                listing.getOrganisationId(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCategory(),
                listing.getQuantityAvailable(),
                listing.getQuantityReserved(),
                listing.getQuantityRemaining(),
                listing.getUnitOfMeasurement(),
                listing.getPreparationDate(),
                listing.getUseByDate(),
                listing.getStorageRequirements(),
                listing.getAllergens(),
                listing.getCollectionDeadline(),
                listing.getLocationCity(),
                listing.getLocationCountry(),
                listing.getDeliveryArrangement(),
                listing.getDeliveryFeeRands(),
                listing.getStatus(),
                listing.isRequestable(),
                listing.getCreatedAt(),
                listing.getUpdatedAt(),
                locationConfirmed
        );
    }
}
