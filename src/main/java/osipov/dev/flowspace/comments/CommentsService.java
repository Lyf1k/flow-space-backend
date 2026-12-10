package osipov.dev.flowspace.comments;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.comments.dto.CommentResponse;
import osipov.dev.flowspace.comments.dto.CreateCommentRequest;
import osipov.dev.flowspace.comments.exceptions.CommentNotFoundException;
import osipov.dev.flowspace.project.ProjectMemberRepository;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.TasksRepository;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.UserRepository;

@Service
public class CommentsService {

    private final UserRepository userRepository;
    private final TasksRepository tasksRepository;
    private final ProjectMemberRepository memberRepository;
    private final CommentRepository commentsRepository;
    private final CurrentUser currentUser;

    public CommentsService(UserRepository userRepository,
            TasksRepository taskRepository,
            ProjectMemberRepository membersRepository, CurrentUser currentUser, CommentRepository commentsRepository) {
        this.userRepository = userRepository;
        this.tasksRepository = taskRepository;
        this.memberRepository = membersRepository;
        this.currentUser = currentUser;
        this.commentsRepository = commentsRepository;

    }

    @Transactional
    public CommentResponse createComment(UUID projectId, UUID taskId, CreateCommentRequest request) {
        var userId = currentUser.getId();
        var user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
        memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ProjectMemberNotFoundException());
        var task = tasksRepository.findByIdAndProject_Id(taskId, projectId)
                .orElseThrow(TaskNotFoundException::new);
        var savedComment = commentsRepository.save(new CommentEntity(task, user, request.content()));
        var commentResponse = new CommentResponse(savedComment.getId(), savedComment.getAuthor().getId(),
                savedComment.getAuthor().getDisplayName(), savedComment.getContent(), savedComment.getCreatedAt());
        return commentResponse;
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getAllComments(UUID projectId, UUID taskId) {
        var userId = currentUser.getId();
        memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ProjectMemberNotFoundException());
        tasksRepository.findByIdAndProject_Id(taskId, projectId)
                .orElseThrow(TaskNotFoundException::new);

        var comments = commentsRepository.findAllByTask_IdOrderByCreatedAtAsc(taskId);
        return comments.stream()
                .map(comment -> new CommentResponse(comment.getId(), comment.getAuthor().getId(),
                        comment.getAuthor().getDisplayName(), comment.getContent(), comment.getCreatedAt()))
                .toList();
    };

    @Transactional
    public void deleteComment(UUID projectId, UUID taskId, UUID commentId) {
        var userId = currentUser.getId();

        memberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(ProjectMemberNotFoundException::new);

        tasksRepository.findByIdAndProject_Id(taskId, projectId)
                .orElseThrow(TaskNotFoundException::new);

        var comment = commentsRepository.findByIdAndTask_Id(commentId, taskId)
                .orElseThrow(CommentNotFoundException::new);

        commentsRepository.delete(comment);
    }

}
