package za.co.y2ih.lastplate.modules.organisation.infrastructure.web;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationAdminService;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.AdminDecisionRequest;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.AuditLogResponse;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.OrganisationResponse;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.web.dto.OrganisationSummaryResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("${api.base-path}/admin/organisations")
public class OrganisationAdminController {

    private final OrganisationAdminService adminService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public OrganisationAdminController(OrganisationAdminService adminService,
                                        OrganisationService organisationService,
                                        AuthenticatedUserContext userContext) {
        this.adminService = adminService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    @GetMapping
    public ResponseEntity<Page<OrganisationSummaryResponse>> listOrganisations(
            @RequestParam(required = false) OrganisationStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<OrganisationSummaryResponse> result =
                adminService.listOrganisations(status, pageable)
                        .map(OrganisationSummaryResponse::from);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrganisationResponse> getOrganisation(@PathVariable UUID id) {
        Organisation org = adminService.getOrganisation(id);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<OrganisationResponse> approve(@PathVariable UUID id) {
        User admin = userContext.getUser();
        Organisation org = adminService.approveOrganisation(id, admin);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<OrganisationResponse> reject(
            @PathVariable UUID id,
            @RequestBody(required = false) AdminDecisionRequest request) {
        User admin = userContext.getUser();
        String reason = request != null ? request.getReason() : null;
        Organisation org = adminService.rejectOrganisation(id, admin, reason);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @PostMapping("/{id}/request-info")
    public ResponseEntity<OrganisationResponse> requestInfo(
            @PathVariable UUID id,
            @RequestBody(required = false) AdminDecisionRequest request) {
        User admin = userContext.getUser();
        String note = request != null ? request.getReason() : null;
        Organisation org = adminService.requestMoreInfo(id, admin, note);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @PostMapping("/{id}/suspend")
    public ResponseEntity<OrganisationResponse> suspend(
            @PathVariable UUID id,
            @RequestBody(required = false) AdminDecisionRequest request) {
        User admin = userContext.getUser();
        String reason = request != null ? request.getReason() : null;
        Organisation org = adminService.suspendOrganisation(id, admin, reason);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @PostMapping("/{id}/reactivate")
    public ResponseEntity<OrganisationResponse> reactivate(@PathVariable UUID id) {
        User admin = userContext.getUser();
        Organisation org = adminService.reactivateOrganisation(id, admin);
        return ResponseEntity.ok(OrganisationResponse.from(org, organisationService.getVerification(org)));
    }

    @GetMapping("/{id}/audit-log")
    public ResponseEntity<List<AuditLogResponse>> getAuditLog(@PathVariable UUID id) {
        // Verify org exists first
        adminService.getOrganisation(id);
        List<AuditLogResponse> logs = adminService.getAuditLog(id).stream()
                .map(AuditLogResponse::from)
                .toList();
        return ResponseEntity.ok(logs);
    }
}
