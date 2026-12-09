package osipov.dev.flowspace.tasks.dto;

import jakarta.validation.constraints.NotNull;
import osipov.dev.flowspace.tasks.TasksStatus;

public record ChangeTaskStatus(
        @NotNull TasksStatus status) {
}
