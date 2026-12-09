package osipov.dev.flowspace.tasks.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record AssignTaskRequest(
                @NotNull UUID assigneeId

) {
}
