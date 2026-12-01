package za.co.y2ih.lastplate.modules.trustandsafety.domain.exception;

import java.util.UUID;

public class ReportNotFoundException extends RuntimeException {
    public ReportNotFoundException(UUID id) {
        super("Report not found: " + id);
    }
}
