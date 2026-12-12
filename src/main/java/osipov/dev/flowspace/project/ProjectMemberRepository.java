package osipov.dev.flowspace.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectMemberRepository
                extends JpaRepository<ProjectMemberEntity, UUID> {

        Optional<ProjectMemberEntity> findByProjectIdAndUserId(
                        UUID projectId,
                        UUID userId);

        List<ProjectMemberEntity> findAllByUser_Id(UUID userId);

        List<ProjectMemberEntity> findProjectMembersByProjectId(UUID projectId);
}