package za.co.y2ih.lastplate.infrastructure.security;

/** The UserInfo endpoint could not be reached, timed out, or returned an error. */
public class UserInfoUnavailableException extends RuntimeException {

    public UserInfoUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
