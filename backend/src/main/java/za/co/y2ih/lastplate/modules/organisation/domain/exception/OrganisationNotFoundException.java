package za.co.y2ih.lastplate.modules.organisation.domain.exception;

import java.util.UUID;

public class OrganisationNotFoundException extends RuntimeException {

    public OrganisationNotFoundException(UUID id) {
        super("Organisation not found: " + id);
    }

    public OrganisationNotFoundException(String message) {
        super(message);
    }
}
