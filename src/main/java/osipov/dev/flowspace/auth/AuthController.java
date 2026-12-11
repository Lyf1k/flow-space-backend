package osipov.dev.flowspace.auth;

import osipov.dev.flowspace.auth.dto.LoginRequest;
import osipov.dev.flowspace.auth.dto.LoginResponse;
import osipov.dev.flowspace.user.UserService;
import osipov.dev.flowspace.user.dto.RegisterRequest;
import osipov.dev.flowspace.user.dto.UserResponse;
import jakarta.validation.Valid;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthService authService;

    public AuthController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(
            @Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        return Map.of(
                "userId", authentication.getPrincipal());
    }
}