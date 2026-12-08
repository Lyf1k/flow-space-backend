package osipov.dev.flowspace.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectMemberRepository
                extends JpaRepository<ProjectMember, UUID> {

        Optional<ProjectMember> findByProjectIdAndUserId(
                        UUID projectId,
                        UUID userId);

        List<ProjectMember> findAllByUser_Id(UUID userId);

        List<ProjectMember> findProjectMembersByProjectId(UUID projectId);
}