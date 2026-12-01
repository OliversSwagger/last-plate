package za.co.y2ih.lastplate.modules.discovery.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.discovery.application.service.AddressSearchService;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto.AddressSearchRequest;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto.AddressSearchResponse;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;

/** Address search for confirming a listing's collection point or a consumer's search origin. */
@RestController
@RequestMapping("${api.base-path}/geocoding")
public class GeocodingController {

    private final AddressSearchService addressSearchService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public GeocodingController(AddressSearchService addressSearchService,
                               OrganisationService organisationService,
                               AuthenticatedUserContext userContext) {
        this.addressSearchService = addressSearchService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    @PostMapping("/addresses/search")
    public ResponseEntity<AddressSearchResponse> search(@Valid @RequestBody AddressSearchRequest request) {
        User user = userContext.getUser();
        Organisation organisation = organisationService.getMyOrganisation(user);
        return ResponseEntity.ok(AddressSearchResponse.from(
                addressSearchService.search(organisation, user, request.query(), request.purpose())));
    }
}
