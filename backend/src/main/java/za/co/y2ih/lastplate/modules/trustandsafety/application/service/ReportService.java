package za.co.y2ih.lastplate.modules.trustandsafety.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.exception.ReportNotFoundException;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.Report;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportStatus;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportTargetType;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.persistence.ReportRepository;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.SubmitReportRequest;

import java.util.List;
import java.util.UUID;

@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final ReportRepository reportRepository;
    private final AuditService auditService;

    public ReportService(ReportRepository reportRepository, AuditService auditService) {
        this.reportRepository = reportRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Report submit(User user, Organisation organisation, SubmitReportRequest request) {
        if (request.getTargetType() != ReportTargetType.OTHER && request.getTargetId() == null) {
            throw new IllegalArgumentException("A target id is required for this report type");
        }
        Report report = new Report(organisation.getId(), user.getId(), request.getTargetType(),
                request.getTargetId(), request.getSubject(), request.getDescription());
        reportRepository.save(report);
        auditService.record(user, "REPORT_SUBMITTED", "REPORT", report.getId(),
                request.getTargetType().name());
        log.info("Report {} submitted by organisation {}", report.getId(), organisation.getId());
        return report;
    }

    @Transactional(readOnly = true)
    public List<Report> getMyReports(Organisation organisation) {
        return reportRepository.findByReporterOrganisationIdOrderByCreatedAtDesc(organisation.getId());
    }

    @Transactional(readOnly = true)
    public Page<Report> listForAdmin(User admin, ReportStatus status, int page, int size) {
        requireAdmin(admin);
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100),
                Sort.by("createdAt").descending());
        return status == null ? reportRepository.findAll(pageable)
                : reportRepository.findByStatus(status, pageable);
    }

    @Transactional(readOnly = true)
    public Report getForAdmin(User admin, UUID id) {
        requireAdmin(admin);
        return find(id);
    }

    @Transactional
    public Report startReview(User admin, UUID id) {
        requireAdmin(admin);
        Report report = find(id);
        report.startReview();
        auditService.record(admin, "REPORT_UNDER_REVIEW", "REPORT", id, null);
        return report;
    }

    @Transactional
    public Report resolve(User admin, UUID id, String note) {
        requireAdmin(admin);
        Report report = find(id);
        report.resolve(admin.getId(), note);
        auditService.record(admin, "REPORT_RESOLVED", "REPORT", id, null);
        return report;
    }

    @Transactional
    public Report dismiss(User admin, UUID id, String note) {
        requireAdmin(admin);
        Report report = find(id);
        report.dismiss(admin.getId(), note);
        auditService.record(admin, "REPORT_DISMISSED", "REPORT", id, null);
        return report;
    }

    private Report find(UUID id) {
        return reportRepository.findById(id).orElseThrow(() -> new ReportNotFoundException(id));
    }

    private void requireAdmin(User user) {
        if (!user.isAdmin()) {
            throw new AccessDeniedException("Administrator access required");
        }
    }
}
