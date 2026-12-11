package osipov.dev.flowspace.user;

import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.testcontainers.postgresql.PostgreSQLContainer;

import osipov.dev.flowspace.user.dto.RegisterRequest;
import osipov.dev.flowspace.user.dto.UserResponse;
import osipov.dev.flowspace.user.exception.EmailAlreadyExistsException;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "app.jwt.expiration=3600000"
})
@Import(UserServiceIntegrationTest.PostgresTestConfiguration.class)
public class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void contextLoads() {

    }

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresTestConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @Test
    void shouldRegisterUser() {
        String email = "test@example.com";
        String displayName = "Test User";
        String password = "password123";
        RegisterRequest request = new RegisterRequest(email, "password123", displayName);

        UserResponse response = userService.register(request);

        assertThat(response).isNotNull();
        assertThat(response.id()).isNotNull();
        assertThat(response.email()).isEqualTo(email);
        assertThat(response.displayName()).isEqualTo(displayName);

        UserEntity savedUser = userRepository.findByEmail(email).orElseThrow();

        assertThat(savedUser.getId()).isEqualTo(response.id());
        assertThat(savedUser.getEmail()).isEqualTo(email);
        assertThat(savedUser.getDisplayName()).isEqualTo(displayName);

        assertThat(passwordEncoder.matches(password, savedUser.getPasswordHash())).isTrue();
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists() throws Exception {
        String email1 = "test@example.com";
        String displayName1 = "Test User";
        String displayName2 = "Test 2 User";
        String password1 = "password1234";
        String password2 = "password1234";
        RegisterRequest request1 = new RegisterRequest(email1, password1, displayName1);
        RegisterRequest request2 = new RegisterRequest(email1, password2, displayName2);

        UserResponse response = userService.register(request1);
        assertThat(response).isNotNull();

        assertThatThrownBy(() -> userService.register(request2)).isInstanceOf(EmailAlreadyExistsException.class);

        UserEntity savedUser = userRepository.findByEmail(email1).orElseThrow();
        assertThat(savedUser.getId()).isEqualTo(response.id());
        assertThat(savedUser.getEmail()).isEqualTo(email1);
        assertThat(savedUser.getDisplayName()).isEqualTo(displayName1);

    }
}
