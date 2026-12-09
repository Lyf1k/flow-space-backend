package osipov.dev.flowspace.tasks.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import osipov.dev.flowspace.tasks.TasksPriority;

/**
 * CreateTaskRequest
 */
public record CreateTaskRequest(
        @NotBlank @Size(max = 200) String title,
        String description,
        UUID assigneeId,
        TasksPriority priority,
        OffsetDateTime dueDate) {
}
