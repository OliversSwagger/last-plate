package za.co.y2ih.lastplate.modules.organisation.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationVerification;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.OrganisationResponse;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.RegisterOrganisationRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.SubmitVerificationRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.UpdateOrganisationRequest;

@RestController
@RequestMapping("${api.base-path}/organisations")
public class OrganisationController {

    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public OrganisationController(OrganisationService organisationService,
                                   AuthenticatedUserContext userContext) {
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    @PostMapping
    public ResponseEntity<OrganisationResponse> register(
            @Valid @RequestBody RegisterOrganisationRequest request) {
        User user = userContext.getUser();
        Organisation org = organisationService.registerOrganisation(user, request);
        OrganisationVerification verification = organisationService.getVerification(org);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(OrganisationResponse.from(org, verification));
    }

    @GetMapping("/me")
    public ResponseEntity<OrganisationResponse> getMyOrganisation() {
        User user = userContext.getUser();
        Organisation org = organisationService.getMyOrganisation(user);
        OrganisationVerification verification = organisationService.getVerification(org);
        return ResponseEntity.ok(OrganisationResponse.from(org, verification));
    }

    @PutMapping("/me")
    public ResponseEntity<OrganisationResponse> updateOrganisation(
            @Valid @RequestBody UpdateOrganisationRequest request) {
        User user = userContext.getUser();
        Organisation org = organisationService.updateOrganisation(user, request);
        OrganisationVerification verification = organisationService.getVerification(org);
        return ResponseEntity.ok(OrganisationResponse.from(org, verification));
    }

    @PostMapping("/me/verification")
    public ResponseEntity<OrganisationResponse> submitVerification(
            @Valid @RequestBody SubmitVerificationRequest request) {
        User user = userContext.getUser();
        Organisation org = organisationService.submitVerification(user, request);
        OrganisationVerification verification = organisationService.getVerification(org);
        return ResponseEntity.ok(OrganisationResponse.from(org, verification));
    }
}
