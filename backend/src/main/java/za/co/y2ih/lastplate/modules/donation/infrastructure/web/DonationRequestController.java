package za.co.y2ih.lastplate.modules.donation.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.donation.application.service.DonationRequestService;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto.CreateDonationRequestRequest;
import za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto.DecisionRequest;
import za.co.y2ih.lastplate.modules.donation.infrastructure.web.dto.DonationRequestResponse;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("${api.base-path}/donation-requests")
public class DonationRequestController {

    private final DonationRequestService donationRequestService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public DonationRequestController(DonationRequestService donationRequestService,
                                      OrganisationService organisationService,
                                      AuthenticatedUserContext userContext) {
        this.donationRequestService = donationRequestService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    /** Consumer: submit a new donation request. */
    @PostMapping
    public ResponseEntity<DonationRequestResponse> submit(
            @Valid @RequestBody CreateDonationRequestRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        DonationRequest dr = donationRequestService.submitRequest(org, request);
        FoodListing listing = donationRequestService.getListingForRequest(dr);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(DonationRequestResponse.from(dr, listing));
    }

    /** Consumer: view own requests. */
    @GetMapping("/my")
    public ResponseEntity<List<DonationRequestResponse>> getMyRequests() {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        List<DonationRequestResponse> responses = donationRequestService.getMyRequests(org)
                .stream()
                .map(dr -> DonationRequestResponse.from(dr,
                        donationRequestService.getListingForRequest(dr)))
                .toList();
        return ResponseEntity.ok(responses);
    }

    /** Provider: view incoming requests for a listing. */
    @GetMapping("/for-listing/{listingId}")
    public ResponseEntity<List<DonationRequestResponse>> getForListing(
            @PathVariable UUID listingId) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        List<DonationRequestResponse> responses =
                donationRequestService.getIncomingRequests(listingId, org)
                        .stream()
                        .map(dr -> DonationRequestResponse.from(dr,
                                donationRequestService.getListingForRequest(dr)))
                        .toList();
        return ResponseEntity.ok(responses);
    }

    /** Get a single request by ID. */
    @GetMapping("/{id}")
    public ResponseEntity<DonationRequestResponse> getById(@PathVariable UUID id) {
        DonationRequest dr = donationRequestService.getRequestById(id);
        FoodListing listing = donationRequestService.getListingForRequest(dr);
        return ResponseEntity.ok(DonationRequestResponse.from(dr, listing));
    }

    /** Provider: approve a pending request. */
    @PostMapping("/{id}/approve")
    public ResponseEntity<DonationRequestResponse> approve(@PathVariable UUID id) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        DonationRequest dr = donationRequestService.approveRequest(id, org);
        FoodListing listing = donationRequestService.getListingForRequest(dr);
        return ResponseEntity.ok(DonationRequestResponse.from(dr, listing));
    }

    /** Provider: reject a pending request. */
    @PostMapping("/{id}/reject")
    public ResponseEntity<DonationRequestResponse> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) DecisionRequest body) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        DonationRequest dr = donationRequestService.rejectRequest(id, org,
                body != null ? body.getReason() : null);
        FoodListing listing = donationRequestService.getListingForRequest(dr);
        return ResponseEntity.ok(DonationRequestResponse.from(dr, listing));
    }

    /** Consumer: cancel a request. */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<DonationRequestResponse> cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) DecisionRequest body) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        DonationRequest dr = donationRequestService.cancelRequest(id, org,
                body != null ? body.getReason() : null);
        FoodListing listing = donationRequestService.getListingForRequest(dr);
        return ResponseEntity.ok(DonationRequestResponse.from(dr, listing));
    }
}
