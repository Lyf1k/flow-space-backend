package osipov.dev.flowspace.user.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserResponse(
                UUID id,
                String email,
                String displayName,
                String avatarUrl,
                OffsetDateTime createdAt) {
}