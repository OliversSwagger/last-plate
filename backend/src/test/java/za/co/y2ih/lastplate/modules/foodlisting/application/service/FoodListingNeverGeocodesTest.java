package za.co.y2ih.lastplate.modules.foodlisting.application.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProvider;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.CreateFoodListingRequest;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.testsupport.RealDbFixture;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Spec 04 test G-08: saving a listing never calls the geocoder. The provider bean is replaced by a
 * mock, then listings are created, updated, published and withdrawn through the service.
 */
@SpringBootTest
@ActiveProfiles("test")
class FoodListingNeverGeocodesTest {

    @MockitoBean private GeocodingProvider geocodingProvider;

    @Autowired private FoodListingService foodListingService;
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
        fixture = new RealDbFixture("never-geocodes-test-", organisationRepository, listingRepository, jdbcTemplate);
        provider = fixture.approvedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);
    }

    @AfterEach
    void cleanUp() {
        if (fixture != null) {
            fixture.cleanUp();
        }
    }

    @Test
    void shouldNeverCallTheGeocoderWhileSavingPublishingEditingOrWithdrawing() {
        CreateFoodListingRequest request = request("1 Long Street", -33.9249, 18.4241);
        FoodListing listing = foodListingService.createListing(provider, request);
        fixture.track(listing.getId());

        foodListingService.updateListing(listing.getId(), provider, request("99 Other Road", null, null));
        foodListingService.updateListing(listing.getId(), provider, request("99 Other Road", -26.2041, 28.0473));
        foodListingService.publishListing(listing.getId(), provider);
        foodListingService.withdrawListing(listing.getId(), provider);

        assertThat(foodListingService.isLocationConfirmed(listing.getId())).isTrue();
        verifyNoInteractions(geocodingProvider);
    }

    private CreateFoodListingRequest request(String address, Double latitude, Double longitude) {
        CreateFoodListingRequest request = new CreateFoodListingRequest();
        request.setTitle("Never geocodes listing");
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
