package za.co.y2ih.lastplate.modules.handover.domain.exception;

import java.util.UUID;

public class HandoverNotFoundException extends RuntimeException {
    public HandoverNotFoundException(UUID id) {
        super("Handover not found: " + id);
    }
    public HandoverNotFoundException(String message) {
        super(message);
    }
}
