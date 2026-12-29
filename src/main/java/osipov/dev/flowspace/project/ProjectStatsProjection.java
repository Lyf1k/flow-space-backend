package osipov.dev.flowspace.project;

import java.util.UUID;

public interface ProjectStatsProjection {

    UUID getProjectId();

    Long getTotalTasks();

    Long getCompletedTasks();

    Long getMembersCount();
}