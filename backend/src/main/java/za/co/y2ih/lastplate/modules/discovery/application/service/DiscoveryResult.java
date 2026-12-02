package za.co.y2ih.lastplate.modules.discovery.application.service;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * A listing as shown in discovery. No exact address, no coordinates.
 *
 * @param distanceKm distance from the search origin rounded to the nearest whole kilometre
 *                   (0 means under 1 km), or null when no origin was given
 */
public record DiscoveryResult(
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
}
