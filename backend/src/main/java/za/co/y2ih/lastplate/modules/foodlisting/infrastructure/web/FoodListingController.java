package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.foodlisting.application.service.FoodListingService;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.CreateFoodListingRequest;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.FoodListingResponse;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("${api.base-path}/food-listings")
public class FoodListingController {

    private final FoodListingService foodListingService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public FoodListingController(FoodListingService foodListingService,
                                  OrganisationService organisationService,
                                  AuthenticatedUserContext userContext) {
        this.foodListingService = foodListingService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    /** Create a new food listing (DRAFT). Service Providers only. */
    @PostMapping
    public ResponseEntity<FoodListingResponse> create(
            @Valid @RequestBody CreateFoodListingRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        FoodListing listing = foodListingService.createListing(org, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ownerView(listing));
    }

    /** List the authenticated organisation's own listings. */
    @GetMapping("/my")
    public ResponseEntity<List<FoodListingResponse>> getMyListings() {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        List<FoodListing> listings = foodListingService.getMyListings(org);
        Set<UUID> confirmed = foodListingService.findLocationConfirmedIds(listings);
        return ResponseEntity.ok(listings.stream()
                .map(l -> FoodListingResponse.from(l, confirmed.contains(l.getId())))
                .toList());
    }

    /** Get a single listing by ID (public — exact address excluded). */
    @GetMapping("/{id}")
    public ResponseEntity<FoodListingResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(FoodListingResponse.from(foodListingService.getListingById(id)));
    }

    /** Browse available listings (Service Consumers + Providers). */
    @GetMapping
    public ResponseEntity<Page<FoodListingResponse>> getAvailable(
            @RequestParam(required = false) FoodCategory category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("collectionDeadline").ascending());
        Page<FoodListingResponse> result =
                foodListingService.getAvailableListings(category, pageable)
                        .map(FoodListingResponse::from);
        return ResponseEntity.ok(result);
    }

    /** Update a listing. */
    @PutMapping("/{id}")
    public ResponseEntity<FoodListingResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody CreateFoodListingRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(ownerView(foodListingService.updateListing(id, org, request)));
    }

    /** Publish a DRAFT listing → AVAILABLE. Requires a confirmed collection location. */
    @PostMapping("/{id}/publish")
    public ResponseEntity<FoodListingResponse> publish(@PathVariable UUID id) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(ownerView(foodListingService.publishListing(id, org)));
    }

    /** Withdraw an AVAILABLE listing. */
    @PostMapping("/{id}/withdraw")
    public ResponseEntity<FoodListingResponse> withdraw(@PathVariable UUID id) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(ownerView(foodListingService.withdrawListing(id, org)));
    }

    /** Response for the owning provider: adds whether a location is confirmed, never the coordinates. */
    private FoodListingResponse ownerView(FoodListing listing) {
        return FoodListingResponse.from(listing, foodListingService.isLocationConfirmed(listing.getId()));
    }
}
