package za.co.y2ih.lastplate.modules.discovery.infrastructure.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProvider;
import za.co.y2ih.lastplate.infrastructure.security.UserInfoProvider;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.ListingLocationRepository;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;
import za.co.y2ih.lastplate.testsupport.RealDbFixture;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Spec 04 endpoint tests: P-01 (privacy of the serialized response), A-09 (old browse route gone),
 * A-10 (browse without an origin), G-09 (a search never calls the geocoder) and the HTTP error
 * mapping. Requests go through the real security chain; only the JWT decoder, the user lookup and
 * the organisation lookup are mocked. The data is real PostgreSQL/PostGIS.
 */
@SpringBootTest
@ActiveProfiles("test")
class DiscoveryEndpointTest {

    private static final double CAPE_LAT = -33.9249;
    private static final double CAPE_LON = 18.4241;
    private static final String EXACT_ADDRESS = "77 Secret Collection Road";

    @Autowired private WebApplicationContext context;
    @Autowired @Qualifier("requestMappingHandlerMapping") private RequestMappingHandlerMapping handlerMapping;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private ListingLocationRepository locationRepository;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private UserInfoProvider userInfoProvider;
    @MockitoBean private OrganisationService organisationService;
    @MockitoBean private GeocodingProvider geocodingProvider;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private MockMvc mockMvc;
    private RealDbFixture fixture;
    private Organisation provider;
    private Organisation consumer;

    @BeforeEach
    void setUp() {
        assumeTrue(datasourceUrl.toLowerCase().contains("test"),
                "Integration test only runs against a database whose URL contains 'test'");
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        fixture = new RealDbFixture("discovery-endpoint-test-", organisationRepository, listingRepository, jdbcTemplate);
        provider = fixture.approvedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);
        consumer = fixture.approvedOrganisation("consumer", PlatformRole.SERVICE_CONSUMER);

        when(jwtDecoder.decode("access-token")).thenReturn(accessToken());
        when(userRepository.findByCognitoSubject("sub-1"))
                .thenReturn(Optional.of(new User("sub-1", "person@example.test", "Person")));
        when(organisationService.getMyOrganisation(any())).thenReturn(consumer);
    }

    @AfterEach
    void cleanUp() {
        if (fixture != null) {
            fixture.cleanUp();
        }
    }

    // ── Authentication and authorisation ─────────────────────────────────

    @Test
    void shouldReturnUnauthorizedWithoutAToken() throws Exception {
        mockMvc.perform(get("/api/v1/discovery/food-listings"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRefuseAServiceProvider() throws Exception {
        when(organisationService.getMyOrganisation(any())).thenReturn(provider);

        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
    }

    // ── P-01: privacy of the serialized response ─────────────────────────

    @Test
    void shouldNeverSerializeTheExactAddressOrCoordinates() throws Exception {
        UUID id = listing("Private test listing", CAPE_LAT + 0.02, CAPE_LON);

        String body = mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))
                        .param("radiusKm", "25")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + id + "')].distanceKm").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).contains(id.toString());
        assertThat(body).doesNotContain(EXACT_ADDRESS);
        assertThat(body).doesNotContain("\"latitude\"", "\"longitude\"", "\"location\"", "\"exactAddress\"",
                "\"address\"");
        // The listing's stored coordinates must not appear as numbers either
        assertThat(body).doesNotContain(String.valueOf(CAPE_LON)).doesNotContain(String.valueOf(CAPE_LAT + 0.02));
    }

    @Test
    void shouldShowAWholeKilometreDistanceForASearchWithAnOrigin() throws Exception {
        UUID id = listing("Distance test listing", CAPE_LAT + 0.045, CAPE_LON); // about 5 km north

        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))
                        .param("radiusKm", "25")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + id + "')].distanceKm").value(5));
    }

    // ── A-10: browse without an origin ───────────────────────────────────

    @Test
    void shouldBrowseWithoutAnOriginIncludingListingsWithoutALocation() throws Exception {
        UUID withoutLocation = listing("No location listing", null, null);

        String body = mockMvc.perform(authorised(get("/api/v1/discovery/food-listings").param("size", "50")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + withoutLocation + "')]").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // A browse has no origin, so there is no distance: the field is present but null
        java.util.List<Object> distances = com.jayway.jsonpath.JsonPath.read(
                body, "$.content[?(@.id == '" + withoutLocation + "')].distanceKm");
        assertThat(distances).hasSize(1);
        assertThat(distances.get(0)).isNull();
    }

    @Test
    void shouldNotListAListingWithoutALocationInADistanceSearch() throws Exception {
        UUID withoutLocation = listing("No location listing", null, null);

        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))
                        .param("radiusKm", "100")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.id == '" + withoutLocation + "')]").isEmpty());
    }

    // ── G-09: a search never calls the geocoder ──────────────────────────

    @Test
    void shouldNeverCallTheGeocoderWhenSearching() throws Exception {
        listing("Geocoder test listing", CAPE_LAT + 0.01, CAPE_LON);

        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))))
                .andExpect(status().isOk());
        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")))
                .andExpect(status().isOk());

        verifyNoInteractions(geocodingProvider);
    }

    // ── HTTP error mapping (A-04..A-07 through the controller) ───────────

    @Test
    void shouldReturnBadRequestForInvalidParameters() throws Exception {
        String[][] badRequests = {
                {"lat", "-33.9"},                                    // latitude without longitude
                {"lon", "18.4"},                                     // longitude without latitude
                {"radiusKm", "10"},                                  // radius without an origin
                {"category", "NOT_A_CATEGORY"},                      // unknown enum value
                {"delivery", "TELEPORT"},                            // unknown enum value
                {"collectBefore", "not-a-date"},                     // unparseable instant
                {"size", "51"},                                      // above the maximum page size
                {"size", "0"},
                {"page", "-1"},
                {"page", "abc"},
        };
        for (String[] parameter : badRequests) {
            mockMvc.perform(authorised(get("/api/v1/discovery/food-listings").param(parameter[0], parameter[1])))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void shouldReturnBadRequestForAnOriginOutsideSouthAfricaOrABadRadius() throws Exception {
        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", "51.5").param("lon", "-0.12")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))
                        .param("radiusKm", "101")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(authorised(get("/api/v1/discovery/food-listings")
                        .param("lat", String.valueOf(CAPE_LAT)).param("lon", String.valueOf(CAPE_LON))
                        .param("radiusKm", "0")))
                .andExpect(status().isBadRequest());
    }

    // ── A-09: the old general browse endpoint is gone ────────────────────

    @Test
    void shouldNoLongerMapAGeneralBrowseGetOnFoodListings() {
        boolean getListMapped = handlerMapping.getHandlerMethods().keySet().stream()
                .anyMatch(info -> hasPath(info, "/api/v1/food-listings") && allows(info, RequestMethod.GET));

        assertThat(getListMapped).as("GET /api/v1/food-listings must no longer exist").isFalse();
    }

    @Test
    void shouldStillMapDetailMyCreateUpdatePublishAndWithdraw() {
        assertThat(isMapped("/api/v1/food-listings/{id}", RequestMethod.GET)).isTrue();
        assertThat(isMapped("/api/v1/food-listings/my", RequestMethod.GET)).isTrue();
        assertThat(isMapped("/api/v1/food-listings", RequestMethod.POST)).isTrue();
        assertThat(isMapped("/api/v1/food-listings/{id}", RequestMethod.PUT)).isTrue();
        assertThat(isMapped("/api/v1/food-listings/{id}/publish", RequestMethod.POST)).isTrue();
        assertThat(isMapped("/api/v1/food-listings/{id}/withdraw", RequestMethod.POST)).isTrue();
        assertThat(isMapped("/api/v1/discovery/food-listings", RequestMethod.GET)).isTrue();
    }

    @Test
    void shouldAnswerTheRetiredBrowseRouteWithMethodNotAllowedNotAListing() throws Exception {
        // POST still exists on this path, so a GET is "method not allowed"
        mockMvc.perform(authorised(get("/api/v1/food-listings")))
                .andExpect(status().isMethodNotAllowed());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder authorised(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer access-token");
    }

    private UUID listing(String title, Double lat, Double lon) {
        FoodListing listing = new FoodListing(provider.getId(), title, null, FoodCategory.OTHER, 10, "portions",
                null, null, null, null, Instant.now().plus(1, ChronoUnit.DAYS), "Testville", "South Africa",
                EXACT_ADDRESS, DeliveryArrangement.COLLECTION, null);
        listing.publish();
        listing = listingRepository.saveAndFlush(listing);
        fixture.track(listing.getId());
        if (lat != null && lon != null) {
            locationRepository.setLocation(listing.getId(), lat, lon);
        }
        return listing.getId();
    }

    private boolean isMapped(String path, RequestMethod method) {
        return handlerMapping.getHandlerMethods().keySet().stream()
                .anyMatch(info -> hasPath(info, path) && allows(info, method));
    }

    private static boolean hasPath(RequestMappingInfo info, String path) {
        Set<String> patterns = info.getPathPatternsCondition() != null
                ? info.getPathPatternsCondition().getPatternValues()
                : Set.of();
        return patterns.contains(path);
    }

    private static boolean allows(RequestMappingInfo info, RequestMethod method) {
        return info.getMethodsCondition().getMethods().contains(method);
    }

    private Jwt accessToken() {
        return Jwt.withTokenValue("access-token")
                .header("alg", "none")
                .subject("sub-1")
                .claim("token_use", "access")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
    }
}
