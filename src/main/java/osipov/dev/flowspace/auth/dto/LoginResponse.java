
package osipov.dev.flowspace.auth.dto;

import java.util.UUID;

public record LoginResponse(
        UUID userId,
        String email,
        String token,
        String tokenType,
        long expiresIn) {
}
