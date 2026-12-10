package osipov.dev.flowspace.tasks;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TasksRepository extends JpaRepository<TaskEntity, UUID> {
    List<TaskEntity> findAllByProject_Id(UUID projectId);
}
