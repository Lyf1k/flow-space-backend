package osipov.dev.flowspace.project.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import osipov.dev.flowspace.project.ProjectRole;

public record ProjectMemberResponse(UUID userId,
        String displayName,
        String email,
        ProjectRole role,
        OffsetDateTime joinedAt) {

}
