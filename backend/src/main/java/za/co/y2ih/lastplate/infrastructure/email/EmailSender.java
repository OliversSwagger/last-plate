package za.co.y2ih.lastplate.infrastructure.email;

/**
 * Port for delivering email. The Amazon SES adapter will implement this interface once the
 * AWS SDK dependency is approved. Until then {@link LoggingEmailSender} is used.
 */
public interface EmailSender {

    /** @throws RuntimeException if delivery failed; the dispatcher will retry. */
    void send(String to, String subject, String body);
}
