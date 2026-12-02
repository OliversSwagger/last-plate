package za.co.y2ih.lastplate.modules.discovery.domain.model;

import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.GeoCoordinates;

import java.time.Instant;

/**
 * Already-validated search parameters handed to the discovery query.
 *
 * @param origin        search origin, or null for a non-spatial browse
 * @param radiusMetres  search radius in metres; required when {@code origin} is set, ignored otherwise
 * @param category      optional category filter
 * @param delivery      optional delivery arrangement filter
 * @param collectBefore optional upper bound for the collection deadline (inclusive)
 * @param now           the instant used for "not past its collection deadline"
 * @param page          zero-based page number
 * @param size          page size (at least 1)
 */
public record DiscoveryCriteria(
        GeoCoordinates origin,
        double radiusMetres,
        FoodCategory category,
        DeliveryArrangement delivery,
        Instant collectBefore,
        Instant now,
        int page,
        int size) {

    public DiscoveryCriteria {
        if (now == null) {
            throw new IllegalArgumentException("now is required");
        }
        if (page < 0 || size < 1) {
            throw new IllegalArgumentException("page must be at least 0 and size at least 1");
        }
        if (origin != null && !(radiusMetres > 0)) {
            throw new IllegalArgumentException("radius must be positive when an origin is given");
        }
    }

    public boolean isSpatial() {
        return origin != null;
    }

    public long offset() {
        return (long) page * size;
    }
}
