package za.co.y2ih.lastplate.modules.trustandsafety.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reports")
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reporter_organisation_id", nullable = false)
    private UUID reporterOrganisationId;

    @Column(name = "reporter_user_id", nullable = false)
    private UUID reporterUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false)
    private ReportTargetType targetType;

    @Column(name = "target_id")
    private UUID targetId;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReportStatus status;

    @Column(name = "resolution_note", columnDefinition = "TEXT")
    private String resolutionNote;

    @Column(name = "resolved_by_user_id")
    private UUID resolvedByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Report() {}

    public Report(UUID reporterOrganisationId, UUID reporterUserId, ReportTargetType targetType,
                  UUID targetId, String subject, String description) {
        this.reporterOrganisationId = reporterOrganisationId;
        this.reporterUserId = reporterUserId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.subject = subject;
        this.description = description;
        this.status = ReportStatus.OPEN;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getReporterOrganisationId() { return reporterOrganisationId; }
    public UUID getReporterUserId() { return reporterUserId; }
    public ReportTargetType getTargetType() { return targetType; }
    public UUID getTargetId() { return targetId; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public ReportStatus getStatus() { return status; }
    public String getResolutionNote() { return resolutionNote; }
    public UUID getResolvedByUserId() { return resolvedByUserId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void startReview() {
        if (status != ReportStatus.OPEN) {
            throw new IllegalStateException("Only OPEN reports can be moved to review");
        }
        status = ReportStatus.UNDER_REVIEW;
        updatedAt = Instant.now();
    }

    public void resolve(UUID adminUserId, String note) {
        close(ReportStatus.RESOLVED, adminUserId, note);
    }

    public void dismiss(UUID adminUserId, String note) {
        close(ReportStatus.DISMISSED, adminUserId, note);
    }

    private void close(ReportStatus target, UUID adminUserId, String note) {
        if (status != ReportStatus.OPEN && status != ReportStatus.UNDER_REVIEW) {
            throw new IllegalStateException("Report is already closed (" + status + ")");
        }
        status = target;
        resolvedByUserId = adminUserId;
        resolutionNote = note;
        updatedAt = Instant.now();
    }
}
