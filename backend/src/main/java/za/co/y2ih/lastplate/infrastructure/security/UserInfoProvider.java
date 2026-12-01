package za.co.y2ih.lastplate.infrastructure.security;

/**
 * Looks up profile data for the holder of a Cognito access token.
 *
 * <p>Cognito access tokens do not carry an {@code email} claim, so the email is retrieved
 * from the UserInfo endpoint the first time a user is seen.</p>
 */
public interface UserInfoProvider {

    /**
     * @return the user's email address, never blank
     * @throws EmailNotAvailableException  Cognito answered but supplied no usable email
     * @throws UserInfoUnavailableException Cognito could not be reached or rejected the request
     */
    String fetchEmail(String accessToken);
}
