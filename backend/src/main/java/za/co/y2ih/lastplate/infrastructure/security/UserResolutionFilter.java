package za.co.y2ih.lastplate.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.filter.OncePerRequestFilter;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

/**
 * Resolves the authenticated application {@link User} from the validated JWT.
 *
 * <p>Must run after Spring Security's bearer-token filter so the {@link Jwt} principal exists.
 * Known users are loaded from the database with no network call. The first time a Cognito
 * subject is seen, the email address is read from the Cognito UserInfo endpoint (access tokens
 * carry no email claim) and stored against that subject. If the email cannot be obtained the
 * request is rejected; a user is never created without an email.</p>
 *
 * <p>Not a Spring bean on purpose; it is created and ordered in {@link SecurityConfiguration}.</p>
 */
public class UserResolutionFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(UserResolutionFilter.class);

    private final UserRepository userRepository;
    private final AuthenticatedUserContext userContext;
    private final UserInfoProvider userInfoProvider;

    public UserResolutionFilter(UserRepository userRepository,
                                AuthenticatedUserContext userContext,
                                UserInfoProvider userInfoProvider) {
        this.userRepository = userRepository;
        this.userContext = userContext;
        this.userInfoProvider = userInfoProvider;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof Jwt jwt) {

            User user;
            try {
                user = resolveUser(jwt);
            } catch (EmailNotAvailableException e) {
                log.warn("Sign-in rejected for subject {}: no email available from Cognito UserInfo",
                        jwt.getSubject());
                reject(response, HttpServletResponse.SC_FORBIDDEN, "EMAIL_REQUIRED",
                        "Your account has no email address available. Sign in again and make sure "
                                + "the email permission is granted.");
                return;
            } catch (UserInfoUnavailableException e) {
                log.error("Cognito UserInfo unavailable while resolving subject {}: {}",
                        jwt.getSubject(), e.getMessage());
                reject(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE, "USER_INFO_UNAVAILABLE",
                        "We could not complete sign-in right now. Please try again shortly.");
                return;
            } catch (AccountConflictException e) {
                log.error("Account conflict while creating user for subject {}", jwt.getSubject());
                reject(response, HttpServletResponse.SC_CONFLICT, "ACCOUNT_CONFLICT",
                        "An account with this email already exists. Please contact support.");
                return;
            }
            userContext.setUser(user);
        }

        filterChain.doFilter(request, response);
    }

    private User resolveUser(Jwt jwt) {
        String subject = jwt.getSubject();
        Optional<User> existing = userRepository.findByCognitoSubject(subject);
        if (existing.isPresent()) {
            return existing.get();
        }

        String email = userInfoProvider.fetchEmail(jwt.getTokenValue());
        log.info("Creating application user for Cognito subject {}", subject);
        try {
            return userRepository.save(new User(subject, email, email));
        } catch (DataIntegrityViolationException e) {
            // Either a parallel first request created this subject a moment ago (fine, reuse it),
            // or the email already belongs to a different subject (a real conflict).
            return userRepository.findByCognitoSubject(subject)
                    .orElseThrow(AccountConflictException::new);
        }
    }

    /** Messages are fixed strings, so building the JSON by hand is safe. */
    private void reject(HttpServletResponse response, int status, String errorCode, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"errorCode\":\"" + errorCode + "\",\"message\":\"" + message
                + "\",\"timestamp\":\"" + Instant.now() + "\"}");
    }

    private static final class AccountConflictException extends RuntimeException {
        AccountConflictException() {
            super("Email already used by another account");
        }
    }
}
