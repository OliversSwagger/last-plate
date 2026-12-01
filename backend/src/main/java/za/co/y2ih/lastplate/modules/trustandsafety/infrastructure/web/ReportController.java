package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.organisation.application.service.OrganisationService;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.trustandsafety.application.service.ReportService;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.ReportResponse;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.SubmitReportRequest;

import java.util.List;

/** Incident reporting for organisation members. */
@RestController
@RequestMapping("${api.base-path}/reports")
public class ReportController {

    private final ReportService reportService;
    private final OrganisationService organisationService;
    private final AuthenticatedUserContext userContext;

    public ReportController(ReportService reportService, OrganisationService organisationService,
                            AuthenticatedUserContext userContext) {
        this.reportService = reportService;
        this.organisationService = organisationService;
        this.userContext = userContext;
    }

    @PostMapping
    public ResponseEntity<ReportResponse> submit(@Valid @RequestBody SubmitReportRequest request) {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(ReportResponse.from(
                reportService.submit(userContext.getUser(), org, request)));
    }

    @GetMapping("/my")
    public ResponseEntity<List<ReportResponse>> myReports() {
        Organisation org = organisationService.getMyOrganisation(userContext.getUser());
        return ResponseEntity.ok(reportService.getMyReports(org).stream()
                .map(ReportResponse::from).toList());
    }
}
