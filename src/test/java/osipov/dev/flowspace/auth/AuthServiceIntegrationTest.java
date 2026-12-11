package osipov.dev.flowspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.BadCredentialsException;
import org.testcontainers.postgresql.PostgreSQLContainer;

import jakarta.transaction.Transactional;
import osipov.dev.flowspace.auth.dto.LoginRequest;
import osipov.dev.flowspace.auth.dto.LoginResponse;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;
import osipov.dev.flowspace.user.UserService;
import osipov.dev.flowspace.user.dto.RegisterRequest;
import osipov.dev.flowspace.user.dto.UserResponse;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "app.jwt.expiration=3600000"
})
@Import(AuthServiceIntegrationTest.PostgresTestConfiguration.class)
@Transactional
public class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private UserService userService;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresTestConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @Test
    void shouldSuccessLogin() {

        RegisterRequest registerRequest = new RegisterRequest("test@example.com", "password123", "Test User");

        UserResponse registeredUser = userService.register(registerRequest);

        LoginRequest request = new LoginRequest("test@example.com", "password123");

        LoginResponse response = authService.login(request);

        assertThat(response).isNotNull();
        assertThat(response.email()).isEqualTo(request.email());
        assertThat(response.token()).isNotNull();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(jwtService.isTokenValid(response.token())).isTrue();
        assertThat(response.userId()).isEqualTo(registeredUser.id());

        UserEntity savedUser = userRepository.findById(response.userId()).orElseThrow();

        assertThat(savedUser.getEmail()).isEqualTo(response.email());
    }

    @Test
    void shouldFailLoginWhenPasswordIncorrect() {
        RegisterRequest registerRequest = new RegisterRequest("test@example.com", "password123", "Test User");

        userService.register(registerRequest);

        LoginRequest request = new LoginRequest("test@example.com", "password22813");
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class).hasMessage("Invalid email or password");

    }

    @Test
    void shouldFailWhenUserNotFound() {
        LoginRequest request = new LoginRequest("test@example1.ru", "password123");

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");
    }

}
