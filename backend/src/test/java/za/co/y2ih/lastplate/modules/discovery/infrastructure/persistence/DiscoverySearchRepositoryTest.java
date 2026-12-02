package za.co.y2ih.lastplate.modules.discovery.infrastructure.persistence;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryCriteria;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryRow;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoverySearchResult;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.GeoCoordinates;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.ListingLocationRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.testsupport.RealDbFixture;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.data.Percentage.withPercentage;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Spec 04 tests D-01..D-14 against the real PostgreSQL/PostGIS test database. Skipped unless the
 * datasource URL contains "test". Each test creates and deletes its own listings; results are
 * filtered to the listings this test created, so any other data in the database cannot interfere.
 */
@SpringBootTest
@ActiveProfiles("test")
class DiscoverySearchRepositoryTest {

    // Cape Town city centre
    private static final double CAPE_LAT = -33.9249;
    private static final double CAPE_LON = 18.4241;
    // Johannesburg
    private static final double JHB_LAT = -26.2041;
    private static final double JHB_LON = 28.0473;
    // Mossel Bay, used where a test needs an area with no other data
    private static final double REMOTE_LAT = -34.18;
    private static final double REMOTE_LON = 22.14;

    private static final double KM_PER_DEGREE_LATITUDE = 111.19;

    @Autowired private DiscoverySearchRepository repository;
    @Autowired private ListingLocationRepository locationRepository;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private RealDbFixture fixture;
    private Organisation provider;
    private final Set<UUID> mine = new HashSet<>();

    @BeforeEach
    void setUp() {
        assumeTrue(datasourceUrl.toLowerCase().contains("test"),
                "Integration test only runs against a database whose URL contains 'test'");
        fixture = new RealDbFixture("discovery-repo-test-", organisationRepository, listingRepository, jdbcTemplate);
        provider = fixture.approvedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);
    }

    @AfterEach
    void cleanUp() {
        if (fixture != null) {
            fixture.cleanUp();
        }
        mine.clear();
    }

    // ── D-01, D-02: radius and ordering ──────────────────────────────────

    @Test
    void shouldReturnOnlyListingsInsideTheRadiusNearestFirst() {
        UUID near2 = at("near-2km", northOfCape(2));
        UUID near8 = at("near-8km", northOfCape(8));
        at("far-30km", northOfCape(30));
        at("far-60km", northOfCape(60));
        noLocation("no-location");

        List<DiscoveryRow> rows = mineOnly(spatial(CAPE_LAT, CAPE_LON, 10));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(near2, near8);
        // Distances agree with an independent haversine calculation (spheroid vs sphere: well under 0.5%)
        assertThat(rows.get(0).distanceMetres() / 1000.0)
                .isCloseTo(haversineKm(CAPE_LAT, CAPE_LON, northOfCape(2), CAPE_LON), withPercentage(0.5));
        assertThat(rows.get(1).distanceMetres() / 1000.0)
                .isCloseTo(haversineKm(CAPE_LAT, CAPE_LON, northOfCape(8), CAPE_LON), withPercentage(0.5));
    }

    @Test
    void shouldReturnEveryLocatedListingWithinALargerRadiusInDistanceOrder() {
        UUID p60 = at("far-60km", northOfCape(60));
        UUID p2 = at("near-2km", northOfCape(2));
        UUID p30 = at("far-30km", northOfCape(30));
        UUID p8 = at("near-8km", northOfCape(8));

        List<DiscoveryRow> rows = mineOnly(spatial(CAPE_LAT, CAPE_LON, 100));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(p2, p8, p30, p60);
    }

    // ── D-03: boundary ───────────────────────────────────────────────────

    @Test
    void shouldIncludeJustInsideTheRadiusAndExcludeJustOutside() {
        UUID inside = at("inside", northOfCape(9.8));
        at("outside", northOfCape(10.2));

        List<DiscoveryRow> rows = mineOnly(spatial(CAPE_LAT, CAPE_LON, 10));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(inside);
    }

    // ── D-04: NULL location ──────────────────────────────────────────────

    @Test
    void shouldNeverReturnAListingWithoutALocationFromADistanceSearch() {
        noLocation("no-location");

        assertThat(mineOnly(spatial(CAPE_LAT, CAPE_LON, 100))).isEmpty();
    }

    // ── D-05: ties and stable paging ─────────────────────────────────────

    @Test
    void shouldBreakDistanceTiesByDeadlineThenIdAndPageStably() {
        Instant base = Instant.now().plus(1, ChronoUnit.DAYS);
        List<UUID> byDeadline = new ArrayList<>();
        // Same position, so identical distance. Created out of deadline order on purpose.
        int[] hours = {5, 1, 4, 2, 3};
        UUID[] ids = new UUID[hours.length];
        for (int i = 0; i < hours.length; i++) {
            ids[i] = listing("tie-" + hours[i], REMOTE_LAT, REMOTE_LON, FoodCategory.OTHER,
                    DeliveryArrangement.COLLECTION, base.plus(hours[i], ChronoUnit.HOURS), 10, l -> { });
        }
        for (int hour = 1; hour <= 5; hour++) {
            for (int i = 0; i < hours.length; i++) {
                if (hours[i] == hour) {
                    byDeadline.add(ids[i]);
                }
            }
        }

        List<UUID> paged = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            DiscoverySearchResult result = repository.search(criteria(
                    new GeoCoordinates(REMOTE_LAT, REMOTE_LON), 1000, null, null, null, page, 2));
            result.rows().forEach(r -> paged.add(r.id()));
        }

        assertThat(paged).containsExactlyElementsOf(byDeadline);
        assertThat(new HashSet<>(paged)).as("no duplicates across pages").hasSize(5);
    }

    // ── D-06, D-07: exclusion rules ──────────────────────────────────────

    @Test
    void shouldExcludeDraftWithdrawnExpiredFullyReservedAndPastDeadlineListings() {
        UUID visible = at("visible", northOfCape(1));
        listing("draft", northOfCape(1), CAPE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                inOneDay(), 10, l -> { }, false);
        listing("withdrawn", northOfCape(1), CAPE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                inOneDay(), 10, FoodListing::withdraw);
        listing("expired", northOfCape(1), CAPE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                inOneDay(), 10, FoodListing::markExpired);
        listing("fully-reserved", northOfCape(1), CAPE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                inOneDay(), 10, l -> l.reserveQuantity(10));
        listing("past-deadline", northOfCape(1), CAPE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                Instant.now().minus(1, ChronoUnit.HOURS), 10, l -> { });

        assertThat(mineOnly(spatial(CAPE_LAT, CAPE_LON, 25))).extracting(DiscoveryRow::id).containsExactly(visible);
        assertThat(mineOnly(browse())).extracting(DiscoveryRow::id).containsExactly(visible);
    }

    @Test
    void shouldExcludeAnAvailableListingWithNoRemainingQuantity() {
        UUID visible = at("visible", northOfCape(1));
        UUID empty = at("no-remaining", northOfCape(1));
        // Status stays AVAILABLE but everything is reserved
        jdbcTemplate.update("UPDATE food_listings SET quantity_reserved = quantity_available WHERE id = ?", empty);

        assertThat(mineOnly(spatial(CAPE_LAT, CAPE_LON, 25))).extracting(DiscoveryRow::id).containsExactly(visible);
    }

    // ── D-08..D-11: filters ──────────────────────────────────────────────

    @Test
    void shouldFilterByCategoryWithinTheRadius() {
        UUID bakeryNear = listing("bakery-near", northOfCape(3), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
        listing("dairy-near", northOfCape(3), CAPE_LON, FoodCategory.DAIRY,
                DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
        listing("bakery-far", northOfCape(60), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });

        List<DiscoveryRow> rows = mineOnly(repository.search(criteria(
                new GeoCoordinates(CAPE_LAT, CAPE_LON), 25_000, FoodCategory.BAKERY, null, null, 0, 50)));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(bakeryNear);
        assertThat(rows.get(0).category()).isEqualTo(FoodCategory.BAKERY);
    }

    @Test
    void shouldFilterByDeliveryArrangementWithinTheRadius() {
        listing("collection", northOfCape(3), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
        UUID free = listing("free", northOfCape(4), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.FREE_DELIVERY, inOneDay(), 10, l -> { });
        listing("paid", northOfCape(5), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.PAID_DELIVERY, inOneDay(), 10, l -> { });

        List<DiscoveryRow> rows = mineOnly(repository.search(criteria(
                new GeoCoordinates(CAPE_LAT, CAPE_LON), 25_000, null, DeliveryArrangement.FREE_DELIVERY, null, 0, 50)));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(free);
        assertThat(rows.get(0).deliveryArrangement()).isEqualTo(DeliveryArrangement.FREE_DELIVERY);
    }

    @Test
    void shouldFilterByCollectBeforeDeadline() {
        Instant now = Instant.now();
        UUID soon = listing("soon", northOfCape(1), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, now.plus(1, ChronoUnit.DAYS), 10, l -> { });
        UUID later = listing("later", northOfCape(2), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, now.plus(3, ChronoUnit.DAYS), 10, l -> { });
        listing("much-later", northOfCape(3), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, now.plus(5, ChronoUnit.DAYS), 10, l -> { });

        List<DiscoveryRow> rows = mineOnly(repository.search(criteria(
                new GeoCoordinates(CAPE_LAT, CAPE_LON), 25_000, null, null, now.plus(4, ChronoUnit.DAYS), 0, 50)));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(soon, later);
    }

    @Test
    void shouldCombineEveryFilterAsAnIntersection() {
        Instant now = Instant.now();
        UUID match = listing("match", northOfCape(2), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.FREE_DELIVERY, now.plus(1, ChronoUnit.DAYS), 10, l -> { });
        listing("wrong-category", northOfCape(2), CAPE_LON, FoodCategory.DAIRY,
                DeliveryArrangement.FREE_DELIVERY, now.plus(1, ChronoUnit.DAYS), 10, l -> { });
        listing("wrong-delivery", northOfCape(2), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.COLLECTION, now.plus(1, ChronoUnit.DAYS), 10, l -> { });
        listing("too-late", northOfCape(2), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.FREE_DELIVERY, now.plus(6, ChronoUnit.DAYS), 10, l -> { });
        listing("too-far", northOfCape(60), CAPE_LON, FoodCategory.BAKERY,
                DeliveryArrangement.FREE_DELIVERY, now.plus(1, ChronoUnit.DAYS), 10, l -> { });

        List<DiscoveryRow> rows = mineOnly(repository.search(criteria(
                new GeoCoordinates(CAPE_LAT, CAPE_LON), 25_000, FoodCategory.BAKERY,
                DeliveryArrangement.FREE_DELIVERY, now.plus(3, ChronoUnit.DAYS), 0, 50)));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(match);
    }

    // ── D-12: non-spatial browse ─────────────────────────────────────────

    @Test
    void shouldBrowseWithoutAnOriginIncludingListingsWithoutLocationOrderedByDeadline() {
        Instant now = Instant.now();
        UUID later = listing("later", northOfCape(1), CAPE_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, now.plus(3, ChronoUnit.DAYS), 10, l -> { });
        UUID earlierNoLocation = listing("earlier-no-location", null, null, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, now.plus(1, ChronoUnit.DAYS), 10, l -> { });

        List<DiscoveryRow> rows = mineOnly(browse());

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(earlierNoLocation, later);
        assertThat(rows).allSatisfy(r -> assertThat(r.distanceMetres()).isNull());
    }

    // ── D-13: totals and paging ──────────────────────────────────────────

    @Test
    void shouldReportTheTotalAndPageContentConsistently() {
        for (int i = 0; i < 7; i++) {
            listing("paged-" + i, REMOTE_LAT, REMOTE_LON, FoodCategory.OTHER, DeliveryArrangement.COLLECTION,
                    inOneDay().plus(i, ChronoUnit.HOURS), 10, l -> { });
        }
        GeoCoordinates origin = new GeoCoordinates(REMOTE_LAT, REMOTE_LON);

        DiscoverySearchResult page0 = repository.search(criteria(origin, 1000, null, null, null, 0, 3));
        DiscoverySearchResult page1 = repository.search(criteria(origin, 1000, null, null, null, 1, 3));
        DiscoverySearchResult page2 = repository.search(criteria(origin, 1000, null, null, null, 2, 3));
        DiscoverySearchResult all = repository.search(criteria(origin, 1000, null, null, null, 0, 100));

        assertThat(page0.rows()).hasSize(3);
        assertThat(page1.rows()).hasSize(3);
        assertThat(page2.rows()).hasSize(1);
        assertThat(page0.totalElements()).isEqualTo(7);
        assertThat(page2.totalElements()).isEqualTo(7);
        assertThat(all.rows()).hasSize(7);
        assertThat(all.totalElements()).isEqualTo(all.rows().size());
    }

    // ── D-14: hemisphere and longitude/latitude order ────────────────────

    @Test
    void shouldMeasureDistancesCorrectlyAcrossTheCountryAndNotSwapLongitudeAndLatitude() {
        UUID nearJohannesburg = listing("near-jhb", JHB_LAT + 0.1, JHB_LON, FoodCategory.OTHER,
                DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
        at("cape-town", CAPE_LAT, CAPE_LON);

        List<DiscoveryRow> rows = mineOnly(spatial(JHB_LAT, JHB_LON, 100));

        assertThat(rows).extracting(DiscoveryRow::id).containsExactly(nearJohannesburg);
        assertThat(rows.get(0).distanceMetres() / 1000.0)
                .isCloseTo(haversineKm(JHB_LAT, JHB_LON, JHB_LAT + 0.1, JHB_LON), withPercentage(0.5));
    }

    @Test
    void shouldNotReturnCoordinatesOrTheExactAddressInTheRowType() {
        // The row type itself must not be able to carry them
        assertThat(DiscoveryRow.class.getRecordComponents())
                .extracting(c -> c.getName())
                .doesNotContain("latitude", "longitude", "location", "exactAddress", "address");
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private static double northOfCape(double km) {
        return CAPE_LAT + km / KM_PER_DEGREE_LATITUDE;
    }

    private static Instant inOneDay() {
        return Instant.now().plus(1, ChronoUnit.DAYS);
    }

    private UUID at(String title, double lat) {
        return at(title, lat, CAPE_LON);
    }

    private UUID at(String title, double lat, double lon) {
        return listing(title, lat, lon, FoodCategory.OTHER, DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
    }

    private UUID noLocation(String title) {
        return listing(title, null, null, FoodCategory.OTHER, DeliveryArrangement.COLLECTION, inOneDay(), 10, l -> { });
    }

    private UUID listing(String title, Double lat, Double lon, FoodCategory category, DeliveryArrangement delivery,
                         Instant deadline, int quantity, Consumer<FoodListing> afterPublish) {
        return listing(title, lat, lon, category, delivery, deadline, quantity, afterPublish, true);
    }

    /** Creates a listing, optionally publishes it, applies a further state change, then stores its location. */
    private UUID listing(String title, Double lat, Double lon, FoodCategory category, DeliveryArrangement delivery,
                         Instant deadline, int quantity, Consumer<FoodListing> afterPublish, boolean publish) {
        BigDecimal fee = delivery == DeliveryArrangement.PAID_DELIVERY ? new BigDecimal("50.00") : null;
        FoodListing listing = new FoodListing(provider.getId(), title, null, category, quantity, "portions",
                null, null, null, null, deadline, "Testville", "South Africa", "1 Private Road", delivery, fee);
        if (publish) {
            listing.publish();
        }
        afterPublish.accept(listing);
        listing = listingRepository.saveAndFlush(listing);
        fixture.track(listing.getId());
        mine.add(listing.getId());
        if (lat != null && lon != null) {
            locationRepository.setLocation(listing.getId(), lat, lon);
        }
        return listing.getId();
    }

    private DiscoverySearchResult spatial(double lat, double lon, int radiusKm) {
        return repository.search(criteria(new GeoCoordinates(lat, lon), radiusKm * 1000.0, null, null, null, 0, 100));
    }

    private DiscoverySearchResult browse() {
        return repository.search(criteria(null, 0, null, null, null, 0, 100));
    }

    private DiscoveryCriteria criteria(GeoCoordinates origin, double radiusMetres, FoodCategory category,
                                       DeliveryArrangement delivery, Instant collectBefore, int page, int size) {
        return new DiscoveryCriteria(origin, radiusMetres, category, delivery, collectBefore, Instant.now(), page, size);
    }

    private List<DiscoveryRow> mineOnly(DiscoverySearchResult result) {
        return result.rows().stream().filter(r -> mine.contains(r.id())).toList();
    }

    /** Great-circle distance on a sphere, used as an independent check of the PostGIS distance. */
    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double radius = 6371.0088;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return radius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
