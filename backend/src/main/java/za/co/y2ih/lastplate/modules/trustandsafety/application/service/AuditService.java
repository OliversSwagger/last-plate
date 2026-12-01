package za.co.y2ih.lastplate.modules.trustandsafety.application.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.model.AuditEvent;
import za.co.y2ih.lastplate.modules.trustandsafety.infrastructure.persistence.AuditEventRepository;

import java.util.UUID;

/**
 * Records and reads audit events. Events are append-only: this service exposes no update or delete.
 * Store identifiers and short descriptions only, never sensitive content.
 */
@Service
public class AuditService {

    private final AuditEventRepository repository;

    public AuditService(AuditEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(User actor, String action, String targetType, UUID targetId, String detail) {
        repository.save(new AuditEvent(actor != null ? actor.getId() : null,
                action, targetType, targetId, detail));
    }

    @Transactional(readOnly = true)
    public Page<AuditEvent> list(User admin, int page, int size) {
        if (!admin.isAdmin()) {
            throw new AccessDeniedException("Administrator access required");
        }
        int boundedSize = Math.min(Math.max(size, 1), 100);
        return repository.findAll(PageRequest.of(Math.max(page, 0), boundedSize,
                Sort.by("createdAt").descending()));
    }
}
