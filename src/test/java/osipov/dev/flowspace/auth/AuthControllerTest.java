package osipov.dev.flowspace.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.core.JsonProcessingException;

import osipov.dev.flowspace.auth.dto.LoginRequest;
import osipov.dev.flowspace.auth.dto.LoginResponse;
import osipov.dev.flowspace.user.UserService;
import osipov.dev.flowspace.user.dto.RegisterRequest;
import osipov.dev.flowspace.user.dto.UserResponse;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuthController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
public class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void shouldLoginSuccessfully() throws Exception {

        LoginResponse expectedResponse = new LoginResponse(
                UUID.randomUUID(),
                "test@example.com",
                "test-jwt-token",
                "Bearer",
                3600);
        when(authService.login(any(LoginRequest.class))).thenReturn(expectedResponse);
        // Act
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                    {
                    "email": "test@example.com",
                    "password": "password123"
                }
                """)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.token").value("test-jwt-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer")).andExpect(jsonPath("$.expiresIn").value(3600));
        // Assert
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsBlankLogin() throws Exception {

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                    {
                    "email": "",
                    "password": "password123"
                }
                """)).andExpect(status().isBadRequest());

        verify(authService, never()).login(any(LoginRequest.class));
        // Assert
    }

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.now();
        UserResponse expectedResponse = new UserResponse(userId, "test@example.com", "Test User", null, createdAt);

        when(userService.register(any(RegisterRequest.class))).thenReturn(expectedResponse);

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(
                """
                        {
                            "displayName": "Test User",
                            "email": "test@example.com",
                            "password": "password123"
                        }
                        """)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(userId.toString()))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.displayName").value("Test User"));

        verify(userService).register(any(RegisterRequest.class));
    }

    @Test
    void shouldReturnBadRequestWhenEmailIsBlankRegister() throws Exception {

        RegisterRequest request = new RegisterRequest("", "password123", "Test User");

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(toJson(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any(RegisterRequest.class));
    }

    @Test
    void shouldReturnBadRequestWhenPasswordIsTooShort() throws Exception {
        RegisterRequest request = new RegisterRequest("test@example.com", "pas123", "Test User");
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(toJson(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any(RegisterRequest.class));
    }

    @Test
    void shouldReturnBadRequestWhenEmailFormanNotCorrect() throws Exception {

        RegisterRequest request = new RegisterRequest("testxampl", "password123", "Test User");

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(toJson(request)))
                .andExpect(status().isBadRequest());

        verify(userService, never()).register(any(RegisterRequest.class));
    }

    private String toJson(Object object) throws JsonProcessingException {
        return objectMapper.writeValueAsString(object);
    }
}
