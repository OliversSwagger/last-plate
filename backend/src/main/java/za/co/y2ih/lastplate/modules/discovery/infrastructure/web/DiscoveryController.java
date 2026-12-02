package za.co.y2ih.lastplate.modules.discovery.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.discovery.application.service.DiscoveryQuery;
import za.co.y2ih.lastplate.modules.discovery.application.service.DiscoveryService;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto.DiscoveryPageResponse;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;

import java.time.Instant;

/** Food discovery for approved Service Consumers. */
@RestController
@RequestMapping("${api.base-path}/discovery/food-listings")
public class DiscoveryController {

    private final DiscoveryService discoveryService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public DiscoveryController(DiscoveryService discoveryService,
                               OrganisationService organisationService,
                               AuthenticatedUserContext userContext) {
        this.discoveryService = discoveryService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    /**
     * Search available food. With {@code lat} and {@code lon} the result is limited to
     * {@code radiusKm} and ordered nearest first; without them it is a browse ordered by deadline.
     */
    @GetMapping
    public ResponseEntity<DiscoveryPageResponse> search(
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lon,
            @RequestParam(required = false) Integer radiusKm,
            @RequestParam(required = false) FoodCategory category,
            @RequestParam(required = false) DeliveryArrangement delivery,
            @RequestParam(required = false) Instant collectBefore,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size) {
        Organisation organisation = organisationService.getMyOrganisation(userContext.getUser());
        DiscoveryQuery query = new DiscoveryQuery(lat, lon, radiusKm, category, delivery, collectBefore, page, size);
        return ResponseEntity.ok(DiscoveryPageResponse.from(discoveryService.search(organisation, query)));
    }
}
