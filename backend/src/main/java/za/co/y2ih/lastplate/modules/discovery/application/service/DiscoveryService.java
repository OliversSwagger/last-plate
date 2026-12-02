package za.co.y2ih.lastplate.modules.discovery.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryCriteria;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryRow;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoverySearchResult;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.DiscoveryProperties;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.persistence.DiscoverySearchRepository;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.GeoCoordinates;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Food discovery for approved Service Consumers (Spec 04).
 *
 * <p>This service never calls the geocoder: the search origin arrives as coordinates the consumer
 * already confirmed or got from the browser. Results carry no exact address and no coordinates,
 * and distances are rounded to whole kilometres. Coordinates are never logged.</p>
 */
@Service
public class DiscoveryService {

    static final int DEFAULT_PAGE_SIZE = 20;

    private static final Logger log = LoggerFactory.getLogger(DiscoveryService.class);

    private final DiscoverySearchRepository repository;
    private final DiscoveryProperties properties;

    public DiscoveryService(DiscoverySearchRepository repository, DiscoveryProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public DiscoveryPage search(Organisation organisation, DiscoveryQuery query) {
        requireApprovedConsumer(organisation);
        DiscoveryCriteria criteria = toCriteria(query);

        DiscoverySearchResult result = repository.search(criteria);

        List<DiscoveryResult> content = result.rows().stream()
                .map(DiscoveryService::toResult)
                .toList();
        int totalPages = (int) Math.ceil((double) result.totalElements() / criteria.size());
        log.info("Discovery search ({}) returned {} of {} listing(s)",
                criteria.isSpatial() ? "distance" : "browse", content.size(), result.totalElements());
        return new DiscoveryPage(content, criteria.page(), criteria.size(), result.totalElements(), totalPages);
    }

    /** Distance shown to consumers: nearest whole kilometre, so 0 means under 0.5 km. */
    static int roundDistanceKm(double metres) {
        return (int) Math.round(metres / 1000.0);
    }

    // ── Validation ───────────────────────────────────────────────────────

    private DiscoveryCriteria toCriteria(DiscoveryQuery query) {
        // Both-or-neither, range and South Africa bounding box are enforced by GeoCoordinates
        Optional<GeoCoordinates> origin = GeoCoordinates.ofNullable(query.latitude(), query.longitude());

        double radiusMetres = 0;
        if (origin.isPresent()) {
            int radiusKm = query.radiusKm() != null ? query.radiusKm() : properties.defaultRadiusKm();
            if (radiusKm < 1 || radiusKm > properties.maxRadiusKm()) {
                throw new IllegalArgumentException(
                        "Radius must be between 1 and " + properties.maxRadiusKm() + " km");
            }
            radiusMetres = radiusKm * 1000.0;
        } else if (query.radiusKm() != null) {
            throw new IllegalArgumentException("A radius can only be used together with a search location");
        }

        if (query.page() < 0) {
            throw new IllegalArgumentException("Page must not be negative");
        }
        int size = query.size() != null ? query.size() : DEFAULT_PAGE_SIZE;
        if (size < 1 || size > properties.maxPageSize()) {
            throw new IllegalArgumentException("Page size must be between 1 and " + properties.maxPageSize());
        }

        return new DiscoveryCriteria(origin.orElse(null), radiusMetres, query.category(), query.delivery(),
                query.collectBefore(), Instant.now(), query.page(), size);
    }

    private void requireApprovedConsumer(Organisation organisation) {
        if (organisation.getPlatformRole() != PlatformRole.SERVICE_CONSUMER
                || organisation.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Only approved Service Consumer organisations can search for food");
        }
    }

    private static DiscoveryResult toResult(DiscoveryRow row) {
        Integer distanceKm = row.distanceMetres() == null ? null : roundDistanceKm(row.distanceMetres());
        return new DiscoveryResult(row.id(), row.title(), row.category(), row.quantityRemaining(),
                row.unitOfMeasurement(), row.collectionDeadline(), row.locationCity(),
                row.deliveryArrangement(), row.deliveryFeeRands(), distanceKm);
    }
}
