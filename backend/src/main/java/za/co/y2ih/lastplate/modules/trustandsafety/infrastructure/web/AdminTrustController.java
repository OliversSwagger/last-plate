package za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web;

import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;
import za.co.y2ih.lastplate.modules.handover.application.service.HandoverService;
import za.co.y2ih.lastplate.modules.handover.infrastructure.web.dto.HandoverResponse;
import za.co.y2ih.lastplate.modules.trustandsafety.application.service.AuditService;
import za.co.y2ih.lastplate.modules.trustandsafety.application.service.ReportService;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportStatus;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.AuditEventResponse;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.ReportDecisionRequest;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.ReportResponse;

import java.util.List;
import java.util.UUID;

/** Administrator-only trust and safety operations. Each service call enforces the admin check. */
@RestController
@RequestMapping("${api.base-path}/admin")
public class AdminTrustController {

    private final ReportService reportService;
    private final AuditService auditService;
    private final HandoverService handoverService;
    private final AuthenticatedUserContext userContext;

    public AdminTrustController(ReportService reportService, AuditService auditService,
                                HandoverService handoverService, AuthenticatedUserContext userContext) {
        this.reportService = reportService;
        this.auditService = auditService;
        this.handoverService = handoverService;
        this.userContext = userContext;
    }

    @GetMapping("/reports")
    public ResponseEntity<Page<ReportResponse>> listReports(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(reportService
                .listForAdmin(userContext.getUser(), status, page, size).map(ReportResponse::from));
    }

    @GetMapping("/reports/{id}")
    public ResponseEntity<ReportResponse> getReport(@PathVariable UUID id) {
        return ResponseEntity.ok(ReportResponse.from(reportService.getForAdmin(userContext.getUser(), id)));
    }

    @PostMapping("/reports/{id}/review")
    public ResponseEntity<ReportResponse> review(@PathVariable UUID id) {
        return ResponseEntity.ok(ReportResponse.from(reportService.startReview(userContext.getUser(), id)));
    }

    @PostMapping("/reports/{id}/resolve")
    public ResponseEntity<ReportResponse> resolve(
            @PathVariable UUID id, @Valid @RequestBody(required = false) ReportDecisionRequest body) {
        return ResponseEntity.ok(ReportResponse.from(reportService.resolve(
                userContext.getUser(), id, body != null ? body.getNote() : null)));
    }

    @PostMapping("/reports/{id}/dismiss")
    public ResponseEntity<ReportResponse> dismiss(
            @PathVariable UUID id, @Valid @RequestBody(required = false) ReportDecisionRequest body) {
        return ResponseEntity.ok(ReportResponse.from(reportService.dismiss(
                userContext.getUser(), id, body != null ? body.getNote() : null)));
    }

    @GetMapping("/audit-events")
    public ResponseEntity<Page<AuditEventResponse>> auditEvents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(auditService.list(userContext.getUser(), page, size)
                .map(AuditEventResponse::from));
    }

    @GetMapping("/handovers/discrepancies")
    public ResponseEntity<List<HandoverResponse>> discrepancies() {
        return ResponseEntity.ok(handoverService.getDiscrepancies(userContext.getUser())
                .stream().map(HandoverResponse::from).toList());
    }
}
