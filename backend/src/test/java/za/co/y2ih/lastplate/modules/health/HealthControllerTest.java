package za.co.y2ih.lastplate.modules.health;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//import org.springframework.test.context.bean.override.mockito.MockitoBean;
//import za.co.y2ih.lastplate.infrastructure.security.UserResolutionFilter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import za.co.y2ih.lastplate.modules.identity.infrastructure.persistence.UserRepository;
import za.co.y2ih.lastplate.infrastructure.security.AuthenticatedUserContext;

import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.web.OAuth2ResourceServerWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;

/**
 * Tests for the public health check endpoint.
 */
//@WebMvcTest(HealthController.class)
@WebMvcTest(
        controllers = HealthController.class,
        properties = "api.base-path=/api/v1"
)
@ImportAutoConfiguration(exclude = {
        OAuth2ResourceServerWebSecurityAutoConfiguration.class,
        OAuth2ResourceServerAutoConfiguration.class
})
class HealthControllerTest {

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AuthenticatedUserContext authenticatedUserContext;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnHealthStatusUp() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.application").value("Last Plate API"))
                .andExpect(jsonPath("$.version").value("1.0.0-SNAPSHOT"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }
}
