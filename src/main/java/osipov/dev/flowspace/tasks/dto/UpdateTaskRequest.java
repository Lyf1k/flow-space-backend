package osipov.dev.flowspace.tasks.dto;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.Size;
import osipov.dev.flowspace.tasks.TasksPriority;

public record UpdateTaskRequest(
        @Size(min = 1, max = 200) String title,
        String description,
        TasksPriority priority,
        OffsetDateTime dueDate) {
}