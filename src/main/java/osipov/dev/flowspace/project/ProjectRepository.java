package osipov.dev.flowspace.project;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<ProjectEntity, UUID> {

    @Query(value = """
            SELECT
                p.id AS "projectId",

                (
                    SELECT COUNT(*)
                    FROM tasks t
                    WHERE t.project_id = p.id
                ) AS "totalTasks",

                (
                    SELECT COUNT(*)
                    FROM tasks t
                    WHERE t.project_id = p.id
                      AND t.status = 'DONE'
                ) AS "completedTasks",

                (
                    SELECT COUNT(*)
                    FROM project_members pm
                    WHERE pm.project_id = p.id
                ) AS "membersCount"

            FROM projects p
            WHERE p.id IN (:projectIds)
            """, nativeQuery = true)

    List<ProjectStatsProjection> findStatsByProjectIds(
            @Param("projectIds") Collection<UUID> projectIds);
}
