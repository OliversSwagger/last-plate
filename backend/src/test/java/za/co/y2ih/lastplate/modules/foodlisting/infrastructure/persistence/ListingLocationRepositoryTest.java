package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.testsupport.RealDbFixture;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Spec 04 tests M-01..M-04 (migration V008) and L-01..L-04 (location storage), against the real
 * PostgreSQL/PostGIS test database. Skipped unless the datasource URL contains "test".
 */
@SpringBootTest
@ActiveProfiles("test")
class ListingLocationRepositoryTest {

    private static final double CAPE_TOWN_LAT = -33.9249;
    private static final double CAPE_TOWN_LON = 18.4241;

    @Autowired private ListingLocationRepository locationRepository;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PlatformTransactionManager transactionManager;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private RealDbFixture fixture;
    private Organisation provider;

    @BeforeEach
    void setUp() {
        assumeTrue(datasourceUrl.toLowerCase().contains("test"),
                "Integration test only runs against a database whose URL contains 'test'");
        fixture = new RealDbFixture("location-repo-test-", organisationRepository, listingRepository, jdbcTemplate);
        provider = fixture.approvedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);
    }

    @AfterEach
    void cleanUp() {
        if (fixture != null) {
            fixture.cleanUp();
        }
    }

    // ── Migration V008 (M-01 .. M-04) ───────────────────────────────────

    @Test
    void shouldStartContextWithMigrationAppliedAndEntityValidationPassing() {
        // M-01: reaching this point means Flyway applied V008 and Hibernate validate accepted the unmapped column
        Integer applied = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE version = '008' AND success = TRUE",
                Integer.class);
        assertThat(applied).isEqualTo(1);
    }

    @Test
    void shouldCreateLocationColumnAsGeographyPoint4326() {
        // M-02
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT type, srid FROM geography_columns "
                        + "WHERE f_table_name = 'food_listings' AND f_geography_column = 'location'");

        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).get("type")).isEqualTo("Point");
        assertThat(((Number) rows.get(0).get("srid")).intValue()).isEqualTo(4326);
    }

    @Test
    void shouldCreateGistIndexOnLocation() {
        // M-03
        List<String> definitions = jdbcTemplate.queryForList(
                "SELECT indexdef FROM pg_indexes "
                        + "WHERE tablename = 'food_listings' AND indexname = 'idx_food_listings_location'",
                String.class);

        assertThat(definitions).hasSize(1);
        assertThat(definitions.get(0).toLowerCase()).contains("using gist");
    }

    @Test
    void shouldLeaveLocationNullForListingsSavedWithoutCoordinates() {
        // M-04
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Main Road");

        assertThat(locationRepository.hasLocation(listing.getId())).isFalse();
        assertThat(fixture.storedCoordinates(listing.getId())).isNull();
    }

    // ── Location storage (L-01 .. L-04) ─────────────────────────────────

    @Test
    void shouldRoundTripLatitudeAndLongitudeInTheRightOrder() {
        // L-01: a swapped ST_MakePoint(lat, lon) would store latitude 18.42 and longitude -33.92
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Main Road");

        int updated = locationRepository.setLocation(listing.getId(), CAPE_TOWN_LAT, CAPE_TOWN_LON);

        assertThat(updated).isEqualTo(1);
        double[] stored = fixture.storedCoordinates(listing.getId());
        assertThat(stored).isNotNull();
        assertThat(stored[0]).isCloseTo(CAPE_TOWN_LAT, org.assertj.core.data.Offset.offset(1e-6));
        assertThat(stored[1]).isCloseTo(CAPE_TOWN_LON, org.assertj.core.data.Offset.offset(1e-6));
    }

    @Test
    void shouldClearLocation() {
        // L-02
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Main Road");
        locationRepository.setLocation(listing.getId(), CAPE_TOWN_LAT, CAPE_TOWN_LON);

        int updated = locationRepository.clearLocation(listing.getId());

        assertThat(updated).isEqualTo(1);
        assertThat(fixture.storedCoordinates(listing.getId())).isNull();
    }

    @Test
    void shouldReportWhetherListingHasLocation() {
        // L-03
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Main Road");
        assertThat(locationRepository.hasLocation(listing.getId())).isFalse();

        locationRepository.setLocation(listing.getId(), CAPE_TOWN_LAT, CAPE_TOWN_LON);

        assertThat(locationRepository.hasLocation(listing.getId())).isTrue();
        assertThat(locationRepository.hasLocation(UUID.randomUUID())).isFalse();
    }

    @Test
    void shouldReturnOnlyIdsThatHaveALocation() {
        FoodListing located = fixture.draftListing(provider.getId(), 5, "1 Main Road");
        FoodListing unlocated = fixture.draftListing(provider.getId(), 5, "2 Main Road");
        locationRepository.setLocation(located.getId(), CAPE_TOWN_LAT, CAPE_TOWN_LON);

        List<UUID> ids = locationRepository.findIdsWithLocation(List.of(located.getId(), unlocated.getId()));

        assertThat(ids).containsExactly(located.getId());
    }

    @Test
    void shouldKeepLocationWhenListingEntityIsUpdatedAndSaved() {
        // L-04: Hibernate writes every mapped column on update; the unmapped location must survive
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Main Road");
        locationRepository.setLocation(listing.getId(), CAPE_TOWN_LAT, CAPE_TOWN_LON);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            FoodListing loaded = listingRepository.findById(listing.getId()).orElseThrow();
            loaded.updateDetails("Renamed", null, FoodCategory.BAKERY, 5, "portions", null, null, null, null,
                    Instant.now().plus(1, ChronoUnit.DAYS), "Testville", "South Africa", "1 Main Road",
                    DeliveryArrangement.COLLECTION, null);
            listingRepository.saveAndFlush(loaded);
        });

        assertThat(locationRepository.hasLocation(listing.getId())).isTrue();
        double[] stored = fixture.storedCoordinates(listing.getId());
        assertThat(stored[0]).isCloseTo(CAPE_TOWN_LAT, org.assertj.core.data.Offset.offset(1e-6));
    }
}
