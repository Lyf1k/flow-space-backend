package osipov.dev.flowspace.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import osipov.dev.flowspace.project.ProjectService;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectResponse;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.dto.AssignTaskRequest;
import osipov.dev.flowspace.tasks.dto.ChangeTaskStatus;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@SpringBootTest(properties = {
                "app.jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
                "app.jwt.expiration=3600000"
})
@Import(TaskServiceIntegrationTest.PostgresTestConfiguration.class)
@Transactional
public class TaskServiceIntegrationTest {

        @Autowired
        private UserRepository userRepository;

        @Autowired
        private ProjectService projectService;

        @Autowired
        private TasksRepository taskRepository;

        @Autowired
        private TasksService taskService;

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
        void contextLoads() {

        }

        @Test
        void shouldCreateTask() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse taskResponse = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription, dueDate, TasksPriority.URGENT);

                assertThat(taskResponse.assigneeId()).isEqualTo(creator.getId());
                assertThat(taskResponse.dueDate()).isEqualTo(dueDate);
                assertThat(taskResponse.title()).isEqualTo("Task name");
                assertThat(taskResponse.description()).isEqualTo("Task description");
                assertThat(taskResponse.projectId()).isEqualTo(projectResponse.id());
                assertThat(taskResponse.priority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.TODO);

                TaskEntity taskEntity = taskRepository.findById(taskResponse.id()).orElseThrow();

                assertThat(taskEntity.getId()).isNotNull();
                assertThat(taskEntity.getPriority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskEntity.getDueDate()).isEqualTo(dueDate);
                assertThat(taskEntity.getTitle()).isEqualTo("Task name");
                assertThat(taskEntity.getDescription()).isEqualTo("Task description");
        }

        @Test
        void shouldCreateTaskWithoutAssignee() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse taskResponse = createTaskResponse(null, projectResponse.id(), projectName,
                                projectDescription, dueDate, TasksPriority.URGENT);

                assertThat(taskResponse.assigneeId()).isNull();
                assertThat(taskResponse.dueDate()).isEqualTo(dueDate);
                assertThat(taskResponse.title()).isEqualTo("Task name");
                assertThat(taskResponse.description()).isEqualTo("Task description");
                assertThat(taskResponse.projectId()).isEqualTo(projectResponse.id());
                assertThat(taskResponse.priority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.TODO);

                TaskEntity taskEntity = taskRepository.findById(taskResponse.id()).orElseThrow();

                assertThat(taskEntity.getId()).isNotNull();
                assertThat(taskEntity.getPriority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskEntity.getAssignee()).isNull();
                assertThat(taskEntity.getDueDate()).isEqualTo(dueDate);
                assertThat(taskEntity.getTitle()).isEqualTo("Task name");
                assertThat(taskEntity.getDescription()).isEqualTo("Task description");
        }

        @Test
        void shouldCreateTaskWithAssignee() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                UserEntity assignee = createUser(true);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                projectService.addMemberToProject(projectResponse.id(), "test123@example.com");

                TaskResponse taskResponse = createTaskResponse(assignee.getId(), projectResponse.id(), projectName,
                                projectDescription, dueDate, TasksPriority.URGENT);

                assertThat(taskResponse.assigneeId()).isEqualTo(assignee.getId());
                assertThat(taskResponse.dueDate()).isEqualTo(dueDate);
                assertThat(taskResponse.title()).isEqualTo("Task name");
                assertThat(taskResponse.description()).isEqualTo("Task description");
                assertThat(taskResponse.projectId()).isEqualTo(projectResponse.id());
                assertThat(taskResponse.priority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.TODO);

                TaskEntity taskEntity = taskRepository.findById(taskResponse.id()).orElseThrow();

                assertThat(taskEntity.getId()).isNotNull();
                assertThat(taskEntity.getPriority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskEntity.getAssignee().getId()).isEqualTo(assignee.getId());
                assertThat(taskEntity.getDueDate()).isEqualTo(dueDate);
                assertThat(taskEntity.getTitle()).isEqualTo("Task name");
                assertThat(taskEntity.getDescription()).isEqualTo("Task description");
        }

        @Test
        void shouldThrowExceptionWhenUserIsNotProjectMember() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                UserEntity assignee = createUser(true);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                CreateTaskRequest createTaskRequest = new CreateTaskRequest("Task name", "Task description",
                                assignee.getId(),
                                TasksPriority.URGENT, dueDate);

                assertThatThrownBy(() -> taskService.createTask(projectResponse.id(), createTaskRequest))
                                .isInstanceOf(ProjectMemberNotFoundException.class);
                assertThat(taskRepository.findAll()).isEmpty();
        }

        @Test
        void shouldThrowExceptionWhenUserNotFound() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                UUID assigneeId = UUID.randomUUID();
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                CreateTaskRequest createTaskRequest = new CreateTaskRequest("Task name", "Task description", assigneeId,
                                TasksPriority.URGENT, dueDate);

                assertThatThrownBy(() -> taskService.createTask(projectResponse.id(), createTaskRequest))
                                .isInstanceOf(UserNotFoundException.class);
                assertThat(taskRepository.findAll()).isEmpty();
        }

        @Test
        void shouldReturnProjectTasks() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);
                TaskResponse task2 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);
                TaskResponse task3 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);

                List<TaskResponse> tasksResponse = taskService.getTasks(projectResponse.id());

                assertThat(tasksResponse)
                                .extracting(TaskResponse::id)
                                .containsExactlyInAnyOrder(task1.id(), task2.id(), task3.id());
        }

        @Test
        void shouldReturnTaskById() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);

                TaskResponse taskResponse = taskService.getTaskById(projectResponse.id(), task1.id());

                assertThat(taskResponse.dueDate()).isEqualTo(dueDate);
                assertThat(taskResponse.title()).isEqualTo("Task name");
                assertThat(taskResponse.description()).isEqualTo("Task description");
                assertThat(taskResponse.projectId()).isEqualTo(projectResponse.id());
                assertThat(taskResponse.priority()).isEqualTo(TasksPriority.URGENT);
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.TODO);
        }

        @Test
        void shouldUpdateTask() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);

                UpdateTaskRequest updateTaskRequest = new UpdateTaskRequest("New title", "New description",
                                TasksPriority.MEDIUM, null);

                TaskResponse taskResponse = taskService.updateTask(projectResponse.id(), task1.id(), updateTaskRequest);

                assertThat(taskResponse.dueDate()).isEqualTo(dueDate);
                assertThat(taskResponse.title()).isEqualTo("New title");
                assertThat(taskResponse.description()).isEqualTo("New description");
                assertThat(taskResponse.projectId()).isEqualTo(projectResponse.id());
                assertThat(taskResponse.priority()).isEqualTo(TasksPriority.MEDIUM);
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.TODO);

                TaskEntity updatedTask = taskRepository.findById(task1.id()).orElseThrow();

                assertThat(updatedTask.getDueDate()).isEqualTo(dueDate);
                assertThat(updatedTask.getTitle()).isEqualTo("New title");
                assertThat(updatedTask.getDescription()).isEqualTo("New description");
                assertThat(updatedTask.getProject().getId()).isEqualTo(projectResponse.id());
                assertThat(updatedTask.getPriority()).isEqualTo(TasksPriority.MEDIUM);
                assertThat(updatedTask.getStatus()).isEqualTo(TasksStatus.TODO);

        }

        @Test
        void shouldChangeTaskStatus() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(creator.getId(), projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);

                ChangeTaskStatus requestChangeStatus = new ChangeTaskStatus(TasksStatus.DONE);
                TaskResponse taskResponse = taskService.changeTaskStatus(requestChangeStatus, projectResponse.id(),
                                task1.id());
                assertThat(taskResponse.status()).isEqualTo(TasksStatus.DONE);
        }

        @Test
        void shouldAssignTask() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                UserEntity assignee = createUser(true);
                UUID creatorId = creator.getId();
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(creatorId, projectResponse.id(), projectName,
                                projectDescription,
                                dueDate, TasksPriority.URGENT);

                projectService.addMemberToProject(projectResponse.id(), "test123@example.com");

                AssignTaskRequest requestAssign = new AssignTaskRequest(assignee.getId());
                TaskResponse taskResponse = taskService.assignTask(requestAssign, projectResponse.id(), task1.id());
                assertThat(taskResponse.assigneeId()).isEqualTo(assignee.getId());
        }

        @Test
        void shouldUnAssignTask() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity user = createUser(false);
                UserEntity assignUser = createUser(true);
                authenticate(user);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse task1 = createTaskResponse(user.getId(), projectResponse.id(), "Task name",
                                "Task description",
                                dueDate, TasksPriority.URGENT);

                projectService.addMemberToProject(projectResponse.id(), "test123@example.com");

                AssignTaskRequest requestChangeStatus = new AssignTaskRequest(assignUser.getId());
                TaskResponse taskResponse = taskService.assignTask(requestChangeStatus, projectResponse.id(),
                                task1.id());
                assertThat(taskResponse.assigneeId()).isEqualTo(assignUser.getId());

                AssignTaskRequest requestChangeStatusToNull = new AssignTaskRequest(null);
                TaskResponse taskResponse2 = taskService.assignTask(requestChangeStatusToNull, projectResponse.id(),
                                task1.id());
                assertThat(taskResponse2.assigneeId()).isNull();

                assertThat(taskRepository.findById(task1.id())).isPresent();
        }

        @Test
        void shouldDeleteTask() {
                String projectName = "Project name";
                String projectDescription = "Project description";

                OffsetDateTime dueDate = OffsetDateTime.of(LocalDateTime.of(2026, 12, 16, 0, 0), ZoneOffset.UTC);

                UserEntity creator = createUser(false);
                authenticate(creator);

                ProjectResponse projectResponse = createProjectResponse(projectName, projectDescription);

                TaskResponse taskResponse = createTaskResponse(creator.getId(), projectResponse.id(), "Task name",
                                "Task description", dueDate, TasksPriority.URGENT);

                taskService.delete(projectResponse.id(), taskResponse.id());

                assertThatThrownBy(() -> taskService.getTaskById(projectResponse.id(), taskResponse.id()))
                                .isInstanceOf(TaskNotFoundException.class);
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
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                user.getId(),
                                null,
                                List.of());

                SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        private ProjectResponse createProjectResponse(String projectName, String projectDescription) {
                CreateProjectRequest request = new CreateProjectRequest(projectName, projectDescription);

                return projectService.create(request);
        }

        private TaskResponse createTaskResponse(UUID creatorId, UUID projectId, String taskTitle,
                        String taskDescription,
                        OffsetDateTime dueDate, TasksPriority priority) {
                CreateTaskRequest createTaskRequest = new CreateTaskRequest("Task name", "Task description", creatorId,
                                priority, dueDate);

                return taskService.createTask(projectId, createTaskRequest);
        }
}