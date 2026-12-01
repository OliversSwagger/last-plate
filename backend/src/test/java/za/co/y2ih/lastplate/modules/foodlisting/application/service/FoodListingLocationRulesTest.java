package za.co.y2ih.lastplate.modules.foodlisting.application.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.ActiveProfiles;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.FoodListingNotFoundException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.LocationNotConfirmedException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.ListingLocationRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.CreateFoodListingRequest;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.testsupport.RealDbFixture;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Spec 04 tests F-01..F-09: coordinate rules in FoodListingService, against the real
 * PostgreSQL/PostGIS test database. Skipped unless the datasource URL contains "test".
 */
@SpringBootTest
@ActiveProfiles("test")
class FoodListingLocationRulesTest {

    private static final double LAT = -33.9249;
    private static final double LON = 18.4241;

    @Autowired private FoodListingService foodListingService;
    @Autowired private ListingLocationRepository locationRepository;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private RealDbFixture fixture;
    private Organisation provider;

    @BeforeEach
    void setUp() {
        assumeTrue(datasourceUrl.toLowerCase().contains("test"),
                "Integration test only runs against a database whose URL contains 'test'");
        fixture = new RealDbFixture("location-rules-test-", organisationRepository, listingRepository, jdbcTemplate);
        provider = fixture.approvedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);
    }

    @AfterEach
    void cleanUp() {
        if (fixture != null) {
            fixture.cleanUp();
        }
    }

    @Test
    void shouldStoreConfirmedCoordinatesWhenCreatingListing() {
        // F-01
        FoodListing listing = create("1 Long Street", LAT, LON);

        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isTrue();
        double[] stored = fixture.storedCoordinates(listing.getId());
        assertThat(stored[0]).isCloseTo(LAT, offset(1e-6));
        assertThat(stored[1]).isCloseTo(LON, offset(1e-6));
    }

    @Test
    void shouldCreateListingWithoutCoordinates() {
        // F-02
        FoodListing listing = create("1 Long Street", null, null);

        assertThat(listing.getStatus()).isEqualTo(ListingStatus.DRAFT);
        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isFalse();
    }

    @Test
    void shouldRejectCoordinatesOutsideSouthAfricaOrIncomplete() {
        assertThatThrownBy(() -> foodListingService.createListing(provider, request("1 Long Street", 51.5, -0.12)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> foodListingService.createListing(provider, request("1 Long Street", LAT, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldReplaceCoordinatesWhenUpdatedWithNewOnes() {
        // F-03
        FoodListing listing = create("1 Long Street", LAT, LON);

        foodListingService.updateListing(listing.getId(), provider, request("1 Long Street", -26.2041, 28.0473));

        double[] stored = fixture.storedCoordinates(listing.getId());
        assertThat(stored[0]).isCloseTo(-26.2041, offset(1e-6));
        assertThat(stored[1]).isCloseTo(28.0473, offset(1e-6));
    }

    @Test
    void shouldClearLocationWhenAddressChangesWithoutNewCoordinates() {
        // F-04
        FoodListing listing = create("1 Long Street", LAT, LON);

        foodListingService.updateListing(listing.getId(), provider, request("99 Different Road", null, null));

        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isFalse();
    }

    @Test
    void shouldKeepLocationWhenAddressIsUnchangedAndNoCoordinatesSupplied() {
        // F-05: also treats surrounding whitespace as unchanged
        FoodListing listing = create("1 Long Street", LAT, LON);

        foodListingService.updateListing(listing.getId(), provider, request("  1 Long Street ", null, null));

        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isTrue();
        assertThat(fixture.storedCoordinates(listing.getId())[0]).isCloseTo(LAT, offset(1e-6));
    }

    @Test
    void shouldRefusePublishWithoutConfirmedLocation() {
        // F-06
        FoodListing listing = create("1 Long Street", null, null);

        assertThatThrownBy(() -> foodListingService.publishListing(listing.getId(), provider))
                .isInstanceOf(LocationNotConfirmedException.class);

        FoodListing reloaded = listingRepository.findById(listing.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).as("failed publish must not change the status").isEqualTo(ListingStatus.DRAFT);
    }

    @Test
    void shouldPublishWhenLocationIsConfirmed() {
        // F-07
        FoodListing listing = create("1 Long Street", LAT, LON);

        FoodListing published = foodListingService.publishListing(listing.getId(), provider);

        assertThat(published.getStatus()).isEqualTo(ListingStatus.AVAILABLE);
        assertThat(listingRepository.findById(listing.getId()).orElseThrow().getStatus())
                .isEqualTo(ListingStatus.AVAILABLE);
    }

    @Test
    void shouldLeaveExistingPublishedListingWithoutLocationValidAndWithdrawable() {
        // F-08: a listing published before V008 has no location and must keep working
        FoodListing listing = fixture.draftListing(provider.getId(), 5, "1 Long Street");
        listing.publish();
        listingRepository.saveAndFlush(listing);
        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isFalse();

        FoodListing withdrawn = foodListingService.withdrawListing(listing.getId(), provider);

        assertThat(withdrawn.getStatus()).isEqualTo(ListingStatus.WITHDRAWN);
    }

    @Test
    void shouldNotAllowAnotherOrganisationToUpdateOrPublishTheListing() {
        // F-09
        FoodListing listing = create("1 Long Street", LAT, LON);
        Organisation otherProvider = fixture.approvedOrganisation("other-provider", PlatformRole.SERVICE_PROVIDER);

        assertThatThrownBy(() -> foodListingService.updateListing(
                listing.getId(), otherProvider, request("1 Long Street", LAT, LON)))
                .isInstanceOf(FoodListingNotFoundException.class);
        assertThatThrownBy(() -> foodListingService.publishListing(listing.getId(), otherProvider))
                .isInstanceOf(FoodListingNotFoundException.class);
    }

    @Test
    void shouldNotAllowServiceConsumerToCreateListing() {
        Organisation consumer = fixture.approvedOrganisation("consumer", PlatformRole.SERVICE_CONSUMER);

        assertThatThrownBy(() -> foodListingService.createListing(consumer, request("1 Long Street", LAT, LON)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldReportConfirmedIdsForOwnerDashboard() {
        FoodListing located = create("1 Long Street", LAT, LON);
        FoodListing unlocated = create("2 Long Street", null, null);

        var ids = foodListingService.findLocationConfirmedIds(java.util.List.of(located, unlocated));

        assertThat(ids).containsExactly(located.getId());
        assertThat(foodListingService.findLocationConfirmedIds(java.util.List.of())).isEmpty();
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private FoodListing create(String address, Double latitude, Double longitude) {
        FoodListing listing = foodListingService.createListing(provider, request(address, latitude, longitude));
        fixture.track(listing.getId());
        return listing;
    }

    private CreateFoodListingRequest request(String address, Double latitude, Double longitude) {
        CreateFoodListingRequest request = new CreateFoodListingRequest();
        request.setTitle("Location rules listing");
        request.setCategory(FoodCategory.OTHER);
        request.setQuantityAvailable(10);
        request.setUnitOfMeasurement("portions");
        request.setCollectionDeadline(Instant.now().plus(1, ChronoUnit.DAYS));
        request.setLocationCity("Testville");
        request.setExactAddress(address);
        request.setLatitude(latitude);
        request.setLongitude(longitude);
        return request;
    }
}
