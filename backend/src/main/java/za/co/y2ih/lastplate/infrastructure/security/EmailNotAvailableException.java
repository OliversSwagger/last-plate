package za.co.y2ih.lastplate.infrastructure.security;

/** UserInfo responded successfully but contained no email address. */
public class EmailNotAvailableException extends RuntimeException {

    public EmailNotAvailableException() {
        super("Cognito UserInfo did not return an email address");
    }
}
