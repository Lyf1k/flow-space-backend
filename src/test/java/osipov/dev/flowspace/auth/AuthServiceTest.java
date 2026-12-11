package osipov.dev.flowspace.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import osipov.dev.flowspace.auth.dto.LoginRequest;
import osipov.dev.flowspace.auth.dto.LoginResponse;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtService jwtService;
    @InjectMocks
    private AuthService authService;

    @Test
    void shouldLoginSuccessfully() {
        String email = "test@example.com";
        String password = "password123";
        LoginRequest request = new LoginRequest(email, password);
        UserEntity user = mock(UserEntity.class);
        UUID userId = UUID.randomUUID();

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("encoded-password");
        when(passwordEncoder.matches(password, "encoded-password")).thenReturn(true);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn(email);
        when(jwtService.generateToken(userId)).thenReturn("test-jwt-token");

        LoginResponse response = authService.login(request);

        assertThat(response.email()).isEqualTo(email);
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.token()).isEqualTo("test-jwt-token");

        verify(userRepository).findByEmail(email);
        verify(passwordEncoder).matches(password, "encoded-password");
        verify(jwtService).generateToken(userId);
    }

    @Test
    void shouldThrowExceptionWhenPasswordIsIncorrect() {
        String email = "test@example.com";
        String password = "password123";
        LoginRequest request = new LoginRequest(email, password);
        UserEntity user = mock(UserEntity.class);

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("encoded-password");
        when(passwordEncoder.matches(password, "encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateToken(any(UUID.class));
    }

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {
        String email = "test@example.com";
        String password = "password123";
        LoginRequest request = new LoginRequest(email, password);

        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request)).isInstanceOf(BadCredentialsException.class)
                .hasMessage("Invalid email or password");

        verify(jwtService, never()).generateToken(any(UUID.class));
        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void shouldNormalizeEmailWhenItContainsWhitespaceAndUppercase() {
        String email = "    Test@example.com    ";
        String password = "password123";
        LoginRequest request = new LoginRequest(email, password);
        UserEntity user = mock(UserEntity.class);
        UUID userId = UUID.randomUUID();
        String correctEmail = "test@example.com";

        when(userRepository.findByEmail(correctEmail)).thenReturn(Optional.of(user));
        when(user.getPasswordHash()).thenReturn("encoded-password");
        when(passwordEncoder.matches(password, "encoded-password")).thenReturn(true);
        when(user.getId()).thenReturn(userId);
        when(user.getEmail()).thenReturn(correctEmail);
        when(jwtService.generateToken(userId)).thenReturn("test-jwt-token");

        LoginResponse response = authService.login(request);

        assertThat(response.email()).isEqualTo(correctEmail);
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.token()).isEqualTo("test-jwt-token");

        verify(userRepository).findByEmail(correctEmail);
        verify(passwordEncoder).matches(password, "encoded-password");
        verify(jwtService).generateToken(userId);
    }
}
