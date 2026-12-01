package za.co.y2ih.lastplate.modules.organisation.domain.exception;

public class OrganisationAlreadyExistsException extends RuntimeException {

    public OrganisationAlreadyExistsException() {
        super("User is already associated with an organisation");
    }
}
