package za.co.y2ih.lastplate.modules.trustandsafety.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.exception.ReportNotFoundException;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.Report;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportStatus;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.ReportTargetType;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.persistence.ReportRepository;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.web.dto.SubmitReportRequest;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock private ReportRepository reportRepository;
    @Mock private AuditService auditService;

    @InjectMocks private ReportService service;

    private User member;
    private User admin;
    private Organisation org;

    @BeforeEach
    void setUp() {
        member = new User("sub-member", "member@test.com", "Member");
        admin = new User("sub-admin", "admin@test.com", "Admin");
        ReflectionTestUtils.setField(admin, "admin", true);
        org = new Organisation("Org", null, PlatformRole.SERVICE_CONSUMER,
                "o@t.com", null, null, null, "CT", "SA");
    }

    @Test
    void shouldSubmitReportAndRecordAuditEvent() {
        when(reportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Report report = service.submit(member, org, request(ReportTargetType.LISTING, UUID.randomUUID()));

        assertThat(report.getStatus()).isEqualTo(ReportStatus.OPEN);
        verify(auditService).record(eq(member), eq("REPORT_SUBMITTED"), eq("REPORT"), any(), eq("LISTING"));
    }

    @Test
    void shouldRequireTargetIdUnlessTypeIsOther() {
        assertThatThrownBy(() -> service.submit(member, org, request(ReportTargetType.HANDOVER, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAllowReportWithoutTargetWhenTypeIsOther() {
        when(reportRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Report report = service.submit(member, org, request(ReportTargetType.OTHER, null));

        assertThat(report.getTargetId()).isNull();
    }

    @Test
    void shouldDenyNonAdminFromResolving() {
        assertThatThrownBy(() -> service.resolve(member, UUID.randomUUID(), "note"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldDenyNonAdminFromListingAllReports() {
        assertThatThrownBy(() -> service.listForAdmin(member, null, 0, 20))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void shouldResolveOpenReportAndRecordAuditEvent() {
        Report report = openReport();
        when(reportRepository.findById(any())).thenReturn(Optional.of(report));

        Report result = service.resolve(admin, UUID.randomUUID(), "Handled with the provider");

        assertThat(result.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(result.getResolutionNote()).isEqualTo("Handled with the provider");
        verify(auditService).record(eq(admin), eq("REPORT_RESOLVED"), eq("REPORT"), any(), eq(null));
    }

    @Test
    void shouldNotAllowClosingAReportTwice() {
        Report report = openReport();
        report.dismiss(null, "duplicate");
        when(reportRepository.findById(any())).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> service.resolve(admin, UUID.randomUUID(), "again"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldNotMoveToReviewUnlessOpen() {
        Report report = openReport();
        report.startReview();
        when(reportRepository.findById(any())).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> service.startReview(admin, UUID.randomUUID()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldThrowWhenReportDoesNotExist() {
        when(reportRepository.findById(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getForAdmin(admin, UUID.randomUUID()))
                .isInstanceOf(ReportNotFoundException.class);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Report openReport() {
        return new Report(UUID.randomUUID(), UUID.randomUUID(), ReportTargetType.OTHER, null, "s", "d");
    }

    private SubmitReportRequest request(ReportTargetType type, UUID targetId) {
        SubmitReportRequest r = new SubmitReportRequest();
        r.setTargetType(type);
        r.setTargetId(targetId);
        r.setSubject("Problem");
        r.setDescription("Something went wrong");
        return r;
    }
}
