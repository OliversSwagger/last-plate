package za.co.y2ih.lastplate.infrastructure.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

/**
 * Calls the Cognito hosted-UI {@code /oauth2/userInfo} endpoint with the caller's access token.
 *
 * <p>Requires the access token to have been issued with the {@code openid} and {@code email}
 * scopes. The token is sent only in the Authorization header and is never logged or
 * included in exception messages.</p>
 */
@Component
public class CognitoUserInfoClient implements UserInfoProvider {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;
    private final String userInfoUri;

    @Autowired
    public CognitoUserInfoClient(@Value("${cognito.userinfo-uri}") String userInfoUri) {
        this(RestClient.builder().requestFactory(timeoutFactory()), userInfoUri);
    }

    /** Visible for tests, which bind a mock server to the builder. */
    CognitoUserInfoClient(RestClient.Builder builder, String userInfoUri) {
        this.restClient = builder.build();
        this.userInfoUri = userInfoUri;
    }

    @Override
    public String fetchEmail(String accessToken) {
        Map<String, Object> body;
        try {
            body = restClient.get()
                    .uri(userInfoUri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(JSON_OBJECT);
        } catch (RestClientException e) {
            throw new UserInfoUnavailableException("Cognito UserInfo request failed", e);
        }

        Object email = body == null ? null : body.get("email");
        if (!(email instanceof String value) || value.isBlank()) {
            throw new EmailNotAvailableException();
        }
        return value.trim();
    }

    private static JdkClientHttpRequestFactory timeoutFactory() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));
        return factory;
    }
}
