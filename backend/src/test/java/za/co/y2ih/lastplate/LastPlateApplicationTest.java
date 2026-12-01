package za.co.y2ih.lastplate;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class LastPlateApplicationTest {

    @Test
    void contextLoads() {
        // Confirms the Spring Boot application context loads successfully
        // with all configured beans, database connection and Flyway migrations.
    }
}
