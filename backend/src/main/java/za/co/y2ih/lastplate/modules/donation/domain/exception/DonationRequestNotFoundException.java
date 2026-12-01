package za.co.y2ih.lastplate.modules.donation.domain.exception;

import java.util.UUID;

public class DonationRequestNotFoundException extends RuntimeException {
    public DonationRequestNotFoundException(UUID id) {
        super("Donation request not found: " + id);
    }
}
