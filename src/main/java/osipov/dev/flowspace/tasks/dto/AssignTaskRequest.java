package osipov.dev.flowspace.tasks.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record AssignTaskRequest(
        @NotBlank UUID assigneeId

) {
}
