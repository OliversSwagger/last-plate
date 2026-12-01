package za.co.y2ih.lastplate.modules.handover.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.handover.application.service.HandoverService;
import za.co.y2ih.lastplate.modules.handover.infrastructure.web.dto.ConfirmHandoverRequest;
import za.co.y2ih.lastplate.modules.handover.infrastructure.web.dto.HandoverResponse;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("${api.base-path}/handovers")
public class HandoverController {

    private final HandoverService handoverService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public HandoverController(HandoverService handoverService,
                               OrganisationService organisationService,
                               AuthenticatedUserContext userContext) {
        this.handoverService = handoverService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    /** Get handover by ID. */
    @GetMapping("/{id}")
    public ResponseEntity<HandoverResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(HandoverResponse.from(handoverService.getById(id)));
    }

    /** Get handover by donation request ID. */
    @GetMapping("/for-request/{requestId}")
    public ResponseEntity<HandoverResponse> getByRequestId(@PathVariable UUID requestId) {
        return ResponseEntity.ok(
                HandoverResponse.from(handoverService.getByDonationRequestId(requestId)));
    }

    /** List all handovers for the authenticated user's organisation. */
    @GetMapping("/my")
    public ResponseEntity<List<HandoverResponse>> getMyHandovers() {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        List<HandoverResponse> responses = handoverService.getMyHandovers(org)
                .stream().map(HandoverResponse::from).toList();
        return ResponseEntity.ok(responses);
    }

    /** Consumer accepts the delivery fee. */
    @PostMapping("/{id}/accept-fee")
    public ResponseEntity<HandoverResponse> acceptFee(@PathVariable UUID id) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(HandoverResponse.from(handoverService.acceptFee(id, org)));
    }

    /** Provider confirms handover with actual quantity. */
    @PostMapping("/{id}/confirm-provider")
    public ResponseEntity<HandoverResponse> confirmByProvider(
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmHandoverRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(HandoverResponse.from(
                handoverService.confirmByProvider(id, org,
                        request.getActualQuantity(), request.getNotes())));
    }

    /** Consumer confirms receipt with actual quantity. */
    @PostMapping("/{id}/confirm-consumer")
    public ResponseEntity<HandoverResponse> confirmByConsumer(
            @PathVariable UUID id,
            @Valid @RequestBody ConfirmHandoverRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(HandoverResponse.from(
                handoverService.confirmByConsumer(id, org,
                        request.getActualQuantity(), request.getNotes())));
    }
}
