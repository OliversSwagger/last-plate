package za.co.y2ih.lastplate.modules.donation.domain.exception;

public class DuplicateRequestException extends RuntimeException {
    public DuplicateRequestException() {
        super("An active request already exists for this listing from your organisation");
    }
}
