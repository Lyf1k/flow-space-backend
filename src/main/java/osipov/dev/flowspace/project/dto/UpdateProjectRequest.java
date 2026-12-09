package osipov.dev.flowspace.project.dto;

import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @Size(min = 1, max = 150) String name,
        @Size(max = 5000) String description) {
}
