package osipov.dev.flowspace.comments;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.testcontainers.postgresql.PostgreSQLContainer;

import jakarta.transaction.Transactional;
import osipov.dev.flowspace.comments.dto.CommentResponse;
import osipov.dev.flowspace.comments.dto.CreateCommentRequest;
import osipov.dev.flowspace.project.ProjectService;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.tasks.TasksPriority;
import osipov.dev.flowspace.tasks.TasksService;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@SpringBootTest(properties = {
        "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
        "app.jwt.expiration=3600000"
})
@Import(CommentServiceIntegrationTest.PostgresTestConfiguration.class)
@Transactional
public class CommentServiceIntegrationTest {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private TasksService taskService;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private CommentsService commentsService;

    @TestConfiguration(proxyBeanMethods = false)
    static class PostgresTestConfiguration {

        @Bean
        @ServiceConnection
        PostgreSQLContainer postgresContainer() {
            return new PostgreSQLContainer("postgres:18-alpine");
        }
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldCreateComment() {
        UserEntity user = createUser(false);
        OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

        authenticate(user);
        CreateCommentRequest createCommentReq = new CreateCommentRequest("Test content");
        ProjectResponse projectResponse = createProjectResponse("Test name", "Test description");
        UUID projectId = projectResponse.id();
        TaskResponse taskResponse = createTaskResponse(user.getId(), projectId, "Test title", "Test description",
                dueDate, TasksPriority.URGENT);
        UUID taskId = taskResponse.id();
        CommentResponse commentResponse = commentsService.createComment(projectId, taskId, createCommentReq);

        assertThat(commentResponse.id()).isNotNull();
        assertThat(commentResponse.authorId()).isEqualTo(user.getId());
        assertThat(commentResponse.authorDisplayName()).isEqualTo(user.getDisplayName());
        assertThat(commentResponse.content()).isEqualTo(createCommentReq.content());

        CommentEntity commentEntity = commentRepository.findByIdAndTask_Id(commentResponse.id(), taskId).orElseThrow();
        assertThat(commentEntity.getId()).isNotNull();
        assertThat(commentEntity.getAuthor()).isSameAs(user);
        assertThat(commentEntity.getContent()).isEqualTo(createCommentReq.content());
    }

    @Test
    void shouldReturnAllComments() {
        UserEntity user = createUser(false);
        OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

        authenticate(user);
        CreateCommentRequest createCommentReq = new CreateCommentRequest("Test content");
        ProjectResponse projectResponse = createProjectResponse("Test name", "Test description");
        UUID projectId = projectResponse.id();
        TaskResponse taskResponse = createTaskResponse(user.getId(), projectId, "Test title", "Test description",
                dueDate, TasksPriority.URGENT);
        UUID taskId = taskResponse.id();
        commentsService.createComment(projectId, taskId, createCommentReq);
        List<CommentResponse> commentsResponse = commentsService.getAllComments(projectId, taskId);
        assertThat(commentsResponse).hasSize(1);
        CommentResponse commentResponse = commentsResponse.getFirst();
        assertThat(commentResponse.id()).isNotNull();
        assertThat(commentResponse.authorId()).isEqualTo(user.getId());
        assertThat(commentResponse.authorDisplayName()).isEqualTo(user.getDisplayName());
        assertThat(commentResponse.content()).isEqualTo(createCommentReq.content());
    }

    @Test
    void shouldDeleteComment() {
        UserEntity user = createUser(false);
        OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

        authenticate(user);
        CreateCommentRequest createCommentReq = new CreateCommentRequest("Test content");
        ProjectResponse projectResponse = createProjectResponse("Test name", "Test description");
        UUID projectId = projectResponse.id();
        TaskResponse taskResponse = createTaskResponse(user.getId(), projectId, "Test title", "Test description",
                dueDate, TasksPriority.URGENT);
        UUID taskId = taskResponse.id();
        CommentResponse commentResponse = commentsService.createComment(projectId, taskId, createCommentReq);
        commentsService.deleteComment(projectId, taskId, commentResponse.id());
        assertThat(commentRepository.findByIdAndTask_Id(commentResponse.id(), taskId)).isEmpty();

    }

    private UserEntity createUser(Boolean isSecondUser) {

        if (isSecondUser) {
            UserEntity user2 = new UserEntity("test123@example.com", "passwordHash", "Creator2");
            user2 = userRepository.save(user2);
            return user2;
        } else {
            UserEntity user = new UserEntity("test@example.com", "passwordHash", "Creator");
            user = userRepository.save(user);
            return user;
        }
    }

    private void authenticate(UserEntity user) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(user.getId(),
                null,
                List.of());

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    private ProjectResponse createProjectResponse(String projectName, String projectDescription) {
        CreateProjectRequest request = new CreateProjectRequest(projectName, projectDescription);

        return projectService.create(request);
    }

    private CommentResponse createCommentResponse(UUID projectId, UUID taskId, String content) {
        CreateCommentRequest createCommentRequest = new CreateCommentRequest(content);

        return commentsService.createComment(projectId, taskId, createCommentRequest);
    }

    private TaskResponse createTaskResponse(UUID creatorId, UUID projectId, String taskTitle, String taskDescription,
            OffsetDateTime dueDate, TasksPriority priority) {
        CreateTaskRequest createTaskRequest = new CreateTaskRequest("Task name", "Task description", creatorId,
                priority, dueDate);

        return taskService.createTask(projectId, createTaskRequest);
    }
}
