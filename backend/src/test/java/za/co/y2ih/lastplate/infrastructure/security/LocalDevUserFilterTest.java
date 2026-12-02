package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Unit tests for the local-development-only user filter. */
@ExtendWith(MockitoExtension.class)
class LocalDevUserFilterTest {

    private static final String EMAIL = "dev.provider@example.test";

    @Mock private UserRepository userRepository;

    private AuthenticatedUserContext userContext;
    private LocalDevUserFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain chain;

    @BeforeEach
    void setUp() {
        userContext = new AuthenticatedUserContext();
        filter = new LocalDevUserFilter(userRepository, userContext);
        request = new MockHttpServletRequest("GET", "/api/v1/organisations/me");
        request.setRequestURI("/api/v1/organisations/me");
        response = new MockHttpServletResponse();
        chain = new MockFilterChain();
    }

    // ── Missing or invalid header ────────────────────────────────────────

    @Test
    void shouldReturnUnauthorizedAndStopWhenTheHeaderIsMissing() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("\"errorCode\":\"DEV_USER_REQUIRED\"");
        assertThat(chain.getRequest()).as("the request must not reach the application").isNull();
        assertThat(userContext.getUser()).isNull();
        verifyNoInteractions(userRepository);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "not-an-email", "a@b", "@example.test", "a b@example.test",
            "user@@example.test", "user@example", "user@example.t", "dev@example.test\r\nX-Evil: 1",
            "dev@example.test, other@example.test", "<script>@example.test"})
    void shouldReturnUnauthorizedForAnInvalidHeaderValue(String value) throws Exception {
        if (value != null) {
            request.addHeader(LocalDevUserFilter.HEADER, value);
        }

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
        assertThat(userContext.getUser()).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldReturnUnauthorizedForATooLongEmail() throws Exception {
        request.addHeader(LocalDevUserFilter.HEADER, "a".repeat(250) + "@example.test");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldNotTreatABearerTokenAsAuthentication() throws Exception {
        request.addHeader("Authorization", "Bearer some-cognito-token");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(chain.getRequest()).isNull();
    }

    // ── Existing user ────────────────────────────────────────────────────

    @Test
    void shouldUseTheExistingUserWithThatEmailAndNotCreateAnother() throws Exception {
        User existing = new User("real-cognito-sub", EMAIL, "Dev Provider");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));
        request.addHeader(LocalDevUserFilter.HEADER, EMAIL);

        filter.doFilter(request, response, chain);

        assertThat(userContext.getUser()).isSameAs(existing);
        assertThat(chain.getRequest()).as("the request continues").isNotNull();
        assertThat(response.getStatus()).isEqualTo(200);
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldTrimAndLowerCaseTheEmailBeforeLookingItUp() throws Exception {
        User existing = new User("sub", EMAIL, EMAIL);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(existing));
        request.addHeader(LocalDevUserFilter.HEADER, "  Dev.Provider@Example.TEST \t");

        filter.doFilter(request, response, chain);

        assertThat(userContext.getUser()).isSameAs(existing);
        verify(userRepository).findByEmail(EMAIL);
    }

    // ── New user ─────────────────────────────────────────────────────────

    @Test
    void shouldCreateALocalUserWhenNoneExists() throws Exception {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        request.addHeader(LocalDevUserFilter.HEADER, EMAIL);

        filter.doFilter(request, response, chain);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getCognitoSubject()).isEqualTo("local-dev|" + EMAIL);
        assertThat(saved.getValue().getEmail()).isEqualTo(EMAIL);
        assertThat(saved.getValue().isAdmin()).as("a created local user is never an administrator").isFalse();
        assertThat(userContext.getUser()).isSameAs(saved.getValue());
        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void shouldReuseTheUserWhenAParallelRequestCreatedItFirst() throws Exception {
        User winner = new User("local-dev|" + EMAIL, EMAIL, EMAIL);
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty()).thenReturn(Optional.of(winner));
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));
        request.addHeader(LocalDevUserFilter.HEADER, EMAIL);

        filter.doFilter(request, response, chain);

        assertThat(userContext.getUser()).isSameAs(winner);
        verify(userRepository, times(2)).findByEmail(EMAIL);
        assertThat(chain.getRequest()).isNotNull();
    }

    // ── Exempt requests ──────────────────────────────────────────────────

    @Test
    void shouldLetTheHealthEndpointThroughWithoutAHeaderOrAUser() throws Exception {
        request = new MockHttpServletRequest("GET", "/api/v1/health");
        request.setRequestURI("/api/v1/health");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
        assertThat(userContext.getUser()).isNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldLetACorsPreflightRequestThroughWithoutAHeader() throws Exception {
        request = new MockHttpServletRequest("OPTIONS", "/api/v1/organisations/me");
        request.setRequestURI("/api/v1/organisations/me");
        request.addHeader("Origin", "http://localhost:5173");
        request.addHeader("Access-Control-Request-Method", "GET");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldNotExemptAPlainOptionsRequestThatIsNotAPreflight() throws Exception {
        request = new MockHttpServletRequest("OPTIONS", "/api/v1/organisations/me");
        request.setRequestURI("/api/v1/organisations/me");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
    }

    @Test
    void shouldNotExemptOtherPathsThatMerelyStartLikeTheHealthPath() throws Exception {
        request = new MockHttpServletRequest("GET", "/api/v1/health/../organisations/me");
        request.setRequestURI("/api/v1/health/../organisations/me");

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
    }

    // ── Header value rules ───────────────────────────────────────────────

    @Test
    void shouldAcceptOrdinaryDeveloperEmailAddresses() {
        assertThat(LocalDevUserFilter.normalise("provider@example.test")).contains("provider@example.test");
        assertThat(LocalDevUserFilter.normalise("a.b+c_d@sub.example.co.za")).contains("a.b+c_d@sub.example.co.za");
        assertThat(LocalDevUserFilter.normalise("ADMIN@Example.Test")).contains("admin@example.test");
    }
}
