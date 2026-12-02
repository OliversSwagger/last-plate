package za.co.y2ih.lastplate.modules.discovery.domain.model;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * One discovery result row. It deliberately has no exact address and no coordinates: the only
 * location information it carries is the approximate city and, for a spatial search, the exact
 * distance in metres (which the service rounds before it leaves the backend).
 *
 * @param distanceMetres geodesic distance from the search origin, or null for a non-spatial browse
 */
public record DiscoveryRow(
        UUID id,
        String title,
        FoodCategory category,
        int quantityRemaining,
        String unitOfMeasurement,
        Instant collectionDeadline,
        String locationCity,
        DeliveryArrangement deliveryArrangement,
        BigDecimal deliveryFeeRands,
        Double distanceMetres) {
}
