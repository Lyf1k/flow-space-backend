package osipov.dev.flowspace.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
import osipov.dev.flowspace.project.ProjectEntity;
import osipov.dev.flowspace.project.ProjectMemberEntity;
import osipov.dev.flowspace.project.ProjectMemberRepository;
import osipov.dev.flowspace.project.ProjectRepository;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;
import osipov.dev.flowspace.user.UserEntity;
import osipov.dev.flowspace.user.UserRepository;

@ExtendWith(MockitoExtension.class)
public class TaskServiceTest {

    @Mock
    private TasksRepository tasksRepostiroy;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository мemberRepository;

    @Mock
    private CurrentUser currentUser;

    @InjectMocks
    private TasksService taskService;

    @Test
    void shouldCreateTask() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID assigneeId = UUID.randomUUID();

        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        UserEntity user = mock(UserEntity.class);
        UserEntity assigneeUser = mock(UserEntity.class);
        ProjectMemberEntity memberUser = mock(ProjectMemberEntity.class);
        ProjectMemberEntity memberAssignee = mock(ProjectMemberEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        CreateTaskRequest taskRequest = new CreateTaskRequest("Test", "Test", assigneeId, TasksPriority.HIGH,
                dueDate);

        when(currentUser.getId()).thenReturn(userId);

        when(assigneeUser.getId()).thenReturn(assigneeId);
        when(memberUser.getProject()).thenReturn(project);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberUser));
        when(мemberRepository.findByProjectIdAndUserId(projectId, assigneeId)).thenReturn(Optional.of(memberAssignee));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(assigneeId)).thenReturn(Optional.of(assigneeUser));
        when(tasksRepostiroy.save(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var actual = taskService.createTask(projectId, taskRequest);

        ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
        verify(tasksRepostiroy).save(captor.capture());

        assertThat(actual.assigneeId()).isEqualTo(assigneeId);
        assertThat(actual.description()).isEqualTo("Test");
        assertThat(actual.title()).isEqualTo("Test");
        assertThat(actual.dueDate()).isEqualTo(dueDate);

        TaskEntity savedTask = captor.getValue();

        assertThat(savedTask.getAssignee()).isEqualTo(assigneeUser);
        assertThat(savedTask.getProject()).isSameAs(project);
        assertThat(savedTask.getDescription()).isEqualTo("Test");
        assertThat(savedTask.getTitle()).isEqualTo("Test");
        assertThat(savedTask.getDueDate()).isEqualTo(dueDate);
        assertThat(savedTask.getCreatedBy()).isSameAs(user);
    }

    @Test
    void shouldCreateTaskWithoutAssignee() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        UserEntity user = mock(UserEntity.class);
        ProjectMemberEntity memberUser = mock(ProjectMemberEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        CreateTaskRequest taskRequest = new CreateTaskRequest("Test", "Test", null, TasksPriority.HIGH,
                dueDate);

        when(currentUser.getId()).thenReturn(userId);

        when(memberUser.getProject()).thenReturn(project);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberUser));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(tasksRepostiroy.save(any(TaskEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var actual = taskService.createTask(projectId, taskRequest);

        ArgumentCaptor<TaskEntity> captor = ArgumentCaptor.forClass(TaskEntity.class);
        verify(tasksRepostiroy).save(captor.capture());

        assertThat(actual.assigneeId()).isNull();
        assertThat(actual.description()).isEqualTo("Test");
        assertThat(actual.title()).isEqualTo("Test");
        assertThat(actual.dueDate()).isEqualTo(dueDate);

        TaskEntity savedTask = captor.getValue();

        assertThat(savedTask.getAssignee()).isNull();
        assertThat(savedTask.getProject()).isSameAs(project);
        assertThat(savedTask.getDescription()).isEqualTo("Test");
        assertThat(savedTask.getTitle()).isEqualTo("Test");
        assertThat(savedTask.getDueDate()).isEqualTo(dueDate);

        verify(мemberRepository, never())
                .findByProjectIdAndUserId(projectId, null);
    }

    @Test
    void shouldThrowExceptionWhenCreateTaskButUserNotProjectMember() {
        UUID userId = UUID.randomUUID();
        UUID userNoMemberId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        UserEntity user = mock(UserEntity.class);
        UserEntity userNoMember = mock(UserEntity.class);
        ProjectMemberEntity memberUser = mock(ProjectMemberEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        CreateTaskRequest taskRequest = new CreateTaskRequest("Test", "Test", userNoMemberId, TasksPriority.HIGH,
                dueDate);

        when(currentUser.getId()).thenReturn(userId);

        when(memberUser.getProject()).thenReturn(project);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberUser));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(userNoMemberId)).thenReturn(Optional.of(userNoMember));

        assertThatThrownBy(() -> taskService.createTask(projectId, taskRequest))
                .isInstanceOf(ProjectMemberNotFoundException.class);

        verify(tasksRepostiroy, never()).save(any(TaskEntity.class));
    }

    @Test
    void shouldThrowExceptionWhenCreateTaskWhenUserNotFound() {
        UUID userId = UUID.randomUUID();
        UUID userNoMemberId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        UserEntity user = mock(UserEntity.class);
        ProjectMemberEntity memberUser = mock(ProjectMemberEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        CreateTaskRequest taskRequest = new CreateTaskRequest("Test", "Test", userNoMemberId, TasksPriority.HIGH,
                dueDate);

        when(currentUser.getId()).thenReturn(userId);

        when(memberUser.getProject()).thenReturn(project);

        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(memberUser));
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userRepository.findById(userNoMemberId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.createTask(projectId, taskRequest))
                .isInstanceOf(UserNotFoundException.class);

        verify(tasksRepostiroy, never()).save(any(TaskEntity.class));
    }

    @Test
    void shouldReturnAllTasksByProjectId() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        ProjectMemberEntity member = mock(ProjectMemberEntity.class);
        UserEntity user = mock(UserEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        List<TaskEntity> allTasks = List
                .of(new TaskEntity(project, user, user, "Test name", "Test description", TasksPriority.HIGH, dueDate));

        when(currentUser.getId()).thenReturn(userId);
        when(project.getId()).thenReturn(projectId);
        when(user.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
        when(tasksRepostiroy.findAllByProject_Id(projectId)).thenReturn(allTasks);

        List<TaskResponse> tasks = taskService.getTasks(projectId);
        assertThat(tasks).hasSize(1);
        assertThat(tasks.getFirst().createdBy()).isEqualTo(user.getId());
        assertThat(tasks.getFirst().projectId()).isEqualTo(projectId);
        assertThat(tasks.getFirst().title()).isEqualTo("Test name");
        assertThat(tasks.getFirst().status()).isEqualTo(TasksStatus.TODO);
        assertThat(tasks.getFirst().priority()).isEqualTo(TasksPriority.HIGH);
    }

    @Test
    void shouldThrowExceptionWhileGetAllTasksByProjectIDWhenUserNotProjectMember() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> taskService.getTasks(projectId)).isInstanceOf(ProjectMemberNotFoundException.class);
    }

    @Test
    void shouldReturnTaskByProjectId() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        ProjectMemberEntity member = mock(ProjectMemberEntity.class);

        UserEntity user = mock(UserEntity.class);
        TaskEntity task = mock(TaskEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);

        when(task.getTitle()).thenReturn("Test name");
        when(task.getId()).thenReturn(taskId);
        when(task.getProject()).thenReturn(project);
        when(task.getCreatedBy()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
        when(project.getId()).thenReturn(projectId);

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(task));

        TaskResponse taskResponse = taskService.getTaskById(projectId, taskId);
        assertThat(taskResponse.id()).isEqualTo(taskId);
        assertThat(taskResponse.title()).isEqualTo("Test name");
    }

    @Test
    void shouldThrowExceptionWhileGetTaskByProjectIdWhenUserNotMember() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.getTaskById(projectId, taskId))
                .isInstanceOf(ProjectMemberNotFoundException.class);

        verify(tasksRepostiroy, never()).findByIdAndProject_Id(any(), any());
    }

    @Test
    void shouldReturnUpdatedTask() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        ProjectMemberEntity member = mock(ProjectMemberEntity.class);

        UserEntity user = mock(UserEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);
        TaskEntity task = new TaskEntity(project, user, user, "New title", "New description", TasksPriority.HIGH,
                dueDate);

        UpdateTaskRequest request = new UpdateTaskRequest("New title", "New description", TasksPriority.HIGH, dueDate);

        when(user.getId()).thenReturn(userId);
        when(project.getId()).thenReturn(projectId);

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(task));

        TaskResponse taskResponse = taskService.updateTask(projectId, taskId, request);
        assertThat(taskResponse.title()).isEqualTo("New title");
        assertThat(taskResponse.description()).isEqualTo("New description");
        assertThat(taskResponse.projectId()).isEqualTo(projectId);
        assertThat(task.getPriority()).isEqualTo(TasksPriority.HIGH);
        assertThat(task.getDueDate()).isEqualTo(dueDate);
    }

    @Test
    void shouldThrowExceptionWhileUpdateTaskWhenUserIsNotProjectMember() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        UpdateTaskRequest request = new UpdateTaskRequest("New title", "New description", TasksPriority.HIGH, dueDate);

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.updateTask(projectId, taskId, request))
                .isInstanceOf(ProjectMemberNotFoundException.class);
        verify(tasksRepostiroy, never()).findByIdAndProject_Id(taskId, projectId);
    }

    @Test
    void shouldDeleteTaskById() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        OffsetDateTime dueDate = OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC);

        ProjectMemberEntity member = mock(ProjectMemberEntity.class);

        UserEntity user = mock(UserEntity.class);
        ProjectEntity project = mock(ProjectEntity.class);
        TaskEntity task = new TaskEntity(project, user, user, "New title", "New description", TasksPriority.HIGH,
                dueDate);

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.of(member));
        when(tasksRepostiroy.findByIdAndProject_Id(taskId, projectId)).thenReturn(Optional.of(task));

        taskService.delete(projectId, taskId);
        verify(tasksRepostiroy).delete(any(TaskEntity.class));

    }

    @Test
    void shouldThrowExceptionWhenDeleteTaskByIdWhileUserIsNotProjectMember() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        when(currentUser.getId()).thenReturn(userId);
        when(мemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.delete(projectId, taskId))
                .isInstanceOf(ProjectMemberNotFoundException.class);
        verify(tasksRepostiroy, never()).findByIdAndProject_Id(taskId, projectId);
    }
}
