package za.co.y2ih.lastplate.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.io.IOException;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * <b>LOCAL DEVELOPMENT ONLY. This filter lets the caller choose who they are.</b>
 *
 * <p>Reads the {@value #HEADER} request header and makes that email address the current user, so the
 * application can be used end to end on a developer machine without Amazon Cognito. An existing
 * user with that email is reused; otherwise a user with the Cognito subject
 * {@code local-dev|<email>} is created. Anyone who can reach the server can act as any user, which
 * is why this class is registered only by {@link LocalSecurityConfiguration} (profile {@code local},
 * bound to the loopback address). It is deliberately not a Spring bean and has no effect under any
 * other profile.</p>
 *
 * <p>A missing or invalid header is answered with 401. The health endpoint and CORS preflight
 * requests are not filtered.</p>
 */
public class LocalDevUserFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Dev-User-Email";
    public static final String SUBJECT_PREFIX = "local-dev|";

    static final String HEALTH_PATH = "/api/v1/health";
    static final int MAX_EMAIL_LENGTH = 254;

    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+'-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Logger log = LoggerFactory.getLogger(LocalDevUserFilter.class);

    private final UserRepository userRepository;
    private final AuthenticatedUserContext userContext;

    public LocalDevUserFilter(UserRepository userRepository, AuthenticatedUserContext userContext) {
        this.userRepository = userRepository;
        this.userContext = userContext;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return CorsUtils.isPreFlightRequest(request) || HEALTH_PATH.equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        Optional<String> email = normalise(request.getHeader(HEADER));
        if (email.isEmpty()) {
            reject(response);
            return;
        }

        User user = resolveUser(email.get());
        userContext.setUser(user);
        log.debug("Local development request authenticated as user {}", user.getId());
        filterChain.doFilter(request, response);
    }

    /** Trims, lower-cases and validates the header value. Empty when it is missing or not a plain email address. */
    static Optional<String> normalise(String headerValue) {
        if (headerValue == null) {
            return Optional.empty();
        }
        String email = headerValue.trim().toLowerCase(Locale.ROOT);
        if (email.isEmpty() || email.length() > MAX_EMAIL_LENGTH || !EMAIL.matcher(email).matches()) {
            return Optional.empty();
        }
        return Optional.of(email);
    }

    private User resolveUser(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> createUser(email));
    }

    private User createUser(String email) {
        try {
            User created = userRepository.save(new User(SUBJECT_PREFIX + email, email, email));
            log.info("Created local development user {}", created.getId());
            return created;
        } catch (DataIntegrityViolationException e) {
            // A parallel first request created the same user a moment ago: reuse it
            return userRepository.findByEmail(email).orElseThrow(() -> e);
        }
    }

    /** The message is a fixed string, so building the JSON by hand is safe. */
    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"errorCode\":\"DEV_USER_REQUIRED\",\"message\":\"Send a valid "
                + HEADER + " header. Local development authentication only.\",\"timestamp\":\""
                + Instant.now() + "\"}");
    }
}
