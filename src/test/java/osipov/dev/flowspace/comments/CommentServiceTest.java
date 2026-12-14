package osipov.dev.flowspace.comments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import osipov.dev.flowspace.auth.CurrentUser;
import osipov.dev.flowspace.comments.dto.CommentResponse;
import osipov.dev.flowspace.comments.dto.CreateCommentRequest;
import osipov.dev.flowspace.comments.exceptions.CommentNotFoundException;
import osipov.dev.flowspace.project.ProjectMemberEntity;
import osipov.dev.flowspace.project.ProjectMemberRepository;
import osipov.dev.flowspace.project.ProjectRepository;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.TaskEntity;
import osipov.dev.flowspace.tasks.TasksRepository;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@ExtendWith(MockitoExtension.class)
public class CommentServiceTest {
    @Mock
    private TasksRepository tasksRepostiroy;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository мemberRepository;

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private CommentsService commentsService;

    @Test
    void shouldCreateComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UserEntity userEntity = mock(UserEntity.class);
        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);
        TaskEntity taskEntity = mock(TaskEntity.class);
        CreateCommentRequest request = new CreateCommentRequest("Hello world!");

        when(currentUser.getId()).thenReturn(userId);

        when(userEntity.getId()).thenReturn(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(userEntity));
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(taskEntity));
        when(commentRepository.save(any(CommentEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CommentResponse response = commentsService.createComment(projectId, taskId, request);

        assertThat(response.authorId()).isEqualTo(userId);
        assertThat(response.content()).isEqualTo("Hello world!");

        ArgumentCaptor<CommentEntity> captor = ArgumentCaptor.forClass(CommentEntity.class);
        verify(commentRepository).save(captor.capture());

        CommentEntity savedComment = captor.getValue();

        assertThat(savedComment.getAuthor()).isSameAs(userEntity);
        assertThat(savedComment.getContent()).isEqualTo("Hello world!");
        assertThat(savedComment.getCreatedAt()).isEqualTo(response.createdAt());
        assertThat(savedComment.getTask()).isSameAs(taskEntity);
    }

    @Test
    void shouldThrowExceptionWhenUserNotFoundWhileCreateComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        CreateCommentRequest request = new CreateCommentRequest("Hello world!");

        when(currentUser.getId()).thenReturn(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.createComment(projectId, taskId, request))
                .isInstanceOf(UserNotFoundException.class);

        verify(commentRepository, never()).save(any(CommentEntity.class));
    }

    @Test
    void shouldThrowExceptionWhenProjectMemberNotFoundWhileCreateComment() {

        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UserEntity userEntity = mock(UserEntity.class);
        CreateCommentRequest request = new CreateCommentRequest("Hello world!");

        when(currentUser.getId()).thenReturn(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(userEntity));
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.createComment(projectId, taskId, request))
                .isInstanceOf(ProjectMemberNotFoundException.class);

        verify(commentRepository, never()).save(any(CommentEntity.class));
    }

    @Test
    void shouldThrowExceptionWhenTaskNotFoundWhileCreateComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UserEntity userEntity = mock(UserEntity.class);
        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);
        CreateCommentRequest request = new CreateCommentRequest("Hello world!");

        when(currentUser.getId()).thenReturn(userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(userEntity));
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.createComment(projectId, taskId, request))
                .isInstanceOf(TaskNotFoundException.class);

        verify(commentRepository, never()).save(any(CommentEntity.class));
    }

    @Test
    void shouldReturnAllComments() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        UserEntity userEntity = mock(UserEntity.class);
        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);
        TaskEntity taskEntity = mock(TaskEntity.class);

        List<CommentEntity> allComments = List.of(new CommentEntity(taskEntity, userEntity, "Hello world!"));

        when(currentUser.getId()).thenReturn(userId);

        when(userEntity.getId()).thenReturn(userId);
        when(userEntity.getDisplayName()).thenReturn("Test");

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(taskEntity));
        when(commentRepository.findAllByTask_IdOrderByCreatedAtAsc(any(UUID.class))).thenReturn(allComments);

        List<CommentResponse> comments = commentsService.getAllComments(projectId, taskId);
        CommentResponse firstComment = comments.getFirst();
        assertThat(comments).hasSize(1);
        assertThat(firstComment.content()).isEqualTo("Hello world!");
        assertThat(firstComment.authorId()).isEqualTo(userId);
        assertThat(firstComment.authorDisplayName()).isEqualTo("Test");

    }

    @Test
    void shouldThrowProjectMemberNotFoundWhileGetComments() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.getAllComments(projectId, taskId))
                .isInstanceOf(ProjectMemberNotFoundException.class);
        verify(commentRepository, never()).findAllByTask_IdOrderByCreatedAtAsc(any(UUID.class));

    }

    @Test
    void shouldThrowTaskNotFoundWhileGetComments() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.getAllComments(projectId, taskId))
                .isInstanceOf(TaskNotFoundException.class);
        verify(commentRepository, never()).findAllByTask_IdOrderByCreatedAtAsc(any(UUID.class));
    }

    @Test
    void shouldDeleteComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);
        TaskEntity taskEntity = mock(TaskEntity.class);
        CommentEntity commentEntity = mock(CommentEntity.class);

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(taskEntity));
        when(commentRepository.findByIdAndTask_Id(any(UUID.class), any(UUID.class)))
                .thenReturn(Optional.of(commentEntity));

        commentsService.deleteComment(projectId, taskId, commentId);
        verify(commentRepository).delete(any(CommentEntity.class));
    }

    @Test
    void shouldThrowTaskNotFoundExceptionWhileDeleteComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.deleteComment(projectId, taskId, commentId))
                .isInstanceOf(TaskNotFoundException.class);
        verify(commentRepository, never()).findByIdAndTask_Id(any(UUID.class), any(UUID.class));
    }

    @Test
    void shouldThrowProjectMemberFoundExceptionWhileDeleteComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.deleteComment(projectId, taskId, commentId))
                .isInstanceOf(ProjectMemberNotFoundException.class);
        verify(commentRepository, never()).findByIdAndTask_Id(any(UUID.class), any(UUID.class));
    }

    @Test
    void shouldThrowCommentNotFoundExceptionWhileDeleteComment() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        ProjectMemberEntity memberEntity = mock(ProjectMemberEntity.class);
        TaskEntity taskEntity = mock(TaskEntity.class);

        when(currentUser.getId()).thenReturn(userId);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberEntity));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(taskEntity));
        when(commentRepository.findByIdAndTask_Id(commentId, taskId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentsService.deleteComment(projectId, taskId, commentId))
                .isInstanceOf(CommentNotFoundException.class);
        verify(commentRepository, never()).delete(any(CommentEntity.class));
    }

}
