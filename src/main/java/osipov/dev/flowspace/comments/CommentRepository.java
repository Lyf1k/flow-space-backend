package osipov.dev.flowspace.comments;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<CommentEntity, UUID> {

    List<CommentEntity> findAllByTask_IdOrderByCreatedAtAsc(UUID taskId);

    Optional<CommentEntity> findByIdAndTask_Id(UUID commentId, UUID taskId);
}
