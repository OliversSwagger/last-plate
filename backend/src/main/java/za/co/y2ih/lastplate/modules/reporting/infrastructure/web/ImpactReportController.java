package za.co.y2ih.lastplate.modules.reporting.infrastructure.web;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.modules.reporting.application.service.ImpactReportService;
import za.co.y2ih.lastplate.modules.reporting.infrastructure.web.dto.ImpactReportResponse;

/** Platform-wide aggregate totals. Contains no organisation-identifying data. */
@RestController
@RequestMapping("${api.base-path}/reports/impact")
public class ImpactReportController {

    private final ImpactReportService service;

    public ImpactReportController(ImpactReportService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<ImpactReportResponse> impact() {
        return ResponseEntity.ok(service.generate());
    }
}
