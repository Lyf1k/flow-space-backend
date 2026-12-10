package osipov.dev.flowspace.comments.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CommentResponse(
        UUID id,
        UUID authorId,
        String authorDisplayName,
        String content,
        OffsetDateTime createdAt) {
}
