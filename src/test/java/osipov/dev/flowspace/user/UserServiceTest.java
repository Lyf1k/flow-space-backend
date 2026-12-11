
package osipov.dev.flowspace.user;

import osipov.dev.flowspace.user.dto.RegisterRequest;
import osipov.dev.flowspace.user.dto.UserResponse;
import osipov.dev.flowspace.user.exception.EmailAlreadyExistsException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

        @Mock
        private UserRepository userRepository;

        @Mock
        private PasswordEncoder passwordEncoder;

        @InjectMocks
        private UserService userService;

        @Test
        void shouldThrowExceptionWhenEmailAlreadyExists() {

                // Arrange — подготовка
                RegisterRequest request = new RegisterRequest(
                                "test@example.com",
                                "password123",
                                "Test User");

                when(userRepository.existsByEmail("test@example.com"))
                                .thenReturn(true);

                // Act + Assert — действие и проверка исключения
                assertThatThrownBy(() -> userService.register(request))
                                .isInstanceOf(EmailAlreadyExistsException.class);

                // Assert — проверяем, что лишние действия не выполнялись
                verify(passwordEncoder, never()).encode(anyString());
                verify(userRepository, never()).save(any(UserEntity.class));
        }

        @Test
        void shouldRegisterUserSuccessfully() {

                RegisterRequest request = new RegisterRequest("    Test@example.com    ", "password123",
                                "   Test User   ");

                // Register
                when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
                when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
                UserEntity persistedUser = mock(UserEntity.class);
                when(userRepository.save(any(UserEntity.class))).thenReturn(persistedUser);

                // User
                UUID userId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();

                when(persistedUser.getId()).thenReturn(userId);
                when(persistedUser.getEmail()).thenReturn("test@example.com");
                when(persistedUser.getDisplayName()).thenReturn("Test User");
                when(persistedUser.getAvatarUrl()).thenReturn(null);
                when(persistedUser.getCreatedAt()).thenReturn(createdAt);

                UserResponse response = userService.register(request);

                assertThat(response.email()).isEqualTo("test@example.com");
                assertThat(response.displayName()).isEqualTo("Test User");
                assertThat(response.id()).isEqualTo(userId);
                assertThat(response.createdAt()).isEqualTo(createdAt);

                verify(userRepository).existsByEmail("test@example.com");
                verify(passwordEncoder).encode("password123");

                ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);

                verify(userRepository).save(captor.capture());

                UserEntity savedUser = captor.getValue();

                assertThat(savedUser.getEmail()).isEqualTo("test@example.com");
                assertThat(savedUser.getPasswordHash()).isEqualTo("encoded-password");
                assertThat(savedUser.getDisplayName()).isEqualTo("Test User");
        }

}
