package za.co.y2ih.lastplate.testsupport;

import org.springframework.jdbc.core.JdbcTemplate;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Creates and cleans up rows in the real PostgreSQL test database for integration tests.
 * Everything it creates (and any listing id passed to {@link #track}) is deleted by {@link #cleanUp}.
 * Notifications are removed by the e-mail prefix of the organisations it creates.
 */
public class RealDbFixture {

    private final String emailPrefix;
    private final OrganisationRepository organisationRepository;
    private final FoodListingRepository listingRepository;
    private final JdbcTemplate jdbcTemplate;

    private final List<UUID> organisationIds = new ArrayList<>();
    private final List<UUID> listingIds = new ArrayList<>();

    public RealDbFixture(String emailPrefix, OrganisationRepository organisationRepository,
                         FoodListingRepository listingRepository, JdbcTemplate jdbcTemplate) {
        this.emailPrefix = emailPrefix;
        this.organisationRepository = organisationRepository;
        this.listingRepository = listingRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public Organisation approvedOrganisation(String label, PlatformRole role) {
        String email = emailPrefix + label + "-" + UUID.randomUUID() + "@example.test";
        Organisation organisation = new Organisation(
                "Fixture " + label, null, role, email, null, null, null, "Testville", "South Africa");
        organisation.transitionTo(OrganisationStatus.APPROVED);
        organisation = organisationRepository.save(organisation);
        organisationIds.add(organisation.getId());
        return organisation;
    }

    /** A DRAFT listing saved directly through the repository, with no location. */
    public FoodListing draftListing(UUID organisationId, int quantity, String exactAddress) {
        FoodListing listing = new FoodListing(
                organisationId, "Fixture listing", null, FoodCategory.OTHER, quantity, "portions",
                null, null, null, null, Instant.now().plus(1, ChronoUnit.DAYS), "Testville",
                "South Africa", exactAddress, DeliveryArrangement.COLLECTION, null);
        listing = listingRepository.saveAndFlush(listing);
        track(listing.getId());
        return listing;
    }

    /** Registers a listing created elsewhere (for example through the service) for cleanup. */
    public void track(UUID listingId) {
        if (!listingIds.contains(listingId)) {
            listingIds.add(listingId);
        }
    }

    /** Latitude and longitude as stored, for assertions only. Null when the location is NULL. */
    public double[] storedCoordinates(UUID listingId) {
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT ST_Y(location::geometry) AS lat, ST_X(location::geometry) AS lon "
                        + "FROM food_listings WHERE id = ?", listingId);
        if (row.get("lat") == null) {
            return null;
        }
        return new double[]{((Number) row.get("lat")).doubleValue(), ((Number) row.get("lon")).doubleValue()};
    }

    public void cleanUp() {
        for (UUID listingId : listingIds) {
            jdbcTemplate.update("DELETE FROM handovers WHERE listing_id = ?", listingId);
            jdbcTemplate.update("DELETE FROM donation_requests WHERE listing_id = ?", listingId);
            jdbcTemplate.update("DELETE FROM food_listings WHERE id = ?", listingId);
        }
        for (UUID organisationId : organisationIds) {
            jdbcTemplate.update("DELETE FROM organisations WHERE id = ?", organisationId);
        }
        jdbcTemplate.update("DELETE FROM notifications WHERE recipient_email LIKE ?", emailPrefix + "%");
        listingIds.clear();
        organisationIds.clear();
    }
}
