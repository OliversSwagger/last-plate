package za.co.y2ih.lastplate.modules.discovery.application.service;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;

import java.time.Instant;

/**
 * Raw search request as supplied by the caller. Everything optional is null when absent; the
 * service validates it before any query runs.
 *
 * @param latitude      search origin latitude (with longitude), or null for a non-spatial browse
 * @param longitude     search origin longitude
 * @param radiusKm      radius in kilometres; only valid with an origin; null means the configured default
 * @param collectBefore only listings whose collection deadline is on or before this instant
 * @param page          zero-based page
 * @param size          page size, or null for the default
 */
public record DiscoveryQuery(
        Double latitude,
        Double longitude,
        Integer radiusKm,
        FoodCategory category,
        DeliveryArrangement delivery,
        Instant collectBefore,
        int page,
        Integer size) {
}
