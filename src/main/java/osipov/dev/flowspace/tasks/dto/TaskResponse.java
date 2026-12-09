package osipov.dev.flowspace.tasks.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import osipov.dev.flowspace.tasks.TasksPriority;
import osipov.dev.flowspace.tasks.TasksStatus;

public record TaskResponse(
        UUID id,
        String title,
        String description,
        UUID projectId,
        UUID assigneeId,
        TasksPriority priority,
        TasksStatus status,
        OffsetDateTime dueDate,
        UUID createdBy,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt) {
}