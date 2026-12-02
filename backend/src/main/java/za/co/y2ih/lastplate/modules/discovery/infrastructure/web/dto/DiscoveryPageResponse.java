package za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto;

import za.co.y2ih.lastplate.modules.discovery.application.service.DiscoveryPage;
import za.co.y2ih.lastplate.modules.discovery.application.service.DiscoveryResult;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * One page of discovery results. By design it has no exact address and no coordinates.
 * {@code distanceKm} is present only for a search with an origin and is rounded to the nearest
 * whole kilometre (0 means under 1 km).
 */
public record DiscoveryPageResponse(
        List<Listing> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {

    public record Listing(
            UUID id,
            String title,
            FoodCategory category,
            int quantityRemaining,
            String unitOfMeasurement,
            Instant collectionDeadline,
            String locationCity,
            DeliveryArrangement deliveryArrangement,
            BigDecimal deliveryFeeRands,
            Integer distanceKm) {

        static Listing from(DiscoveryResult result) {
            return new Listing(result.id(), result.title(), result.category(), result.quantityRemaining(),
                    result.unitOfMeasurement(), result.collectionDeadline(), result.locationCity(),
                    result.deliveryArrangement(), result.deliveryFeeRands(), result.distanceKm());
        }
    }

    public static DiscoveryPageResponse from(DiscoveryPage page) {
        return new DiscoveryPageResponse(
                page.content().stream().map(Listing::from).toList(),
                page.page(), page.size(), page.totalElements(), page.totalPages());
    }
}
