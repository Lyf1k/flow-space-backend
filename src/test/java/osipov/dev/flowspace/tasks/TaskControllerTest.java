package osipov.dev.flowspace.tasks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import osipov.dev.flowspace.auth.JwtAuthenticationFilter;
import osipov.dev.flowspace.auth.JwtService;
import osipov.dev.flowspace.auth.RestAuthenticationEntryPoint;
import osipov.dev.flowspace.auth.SecurityConfig;
import osipov.dev.flowspace.tasks.dto.AssignTaskRequest;
import osipov.dev.flowspace.tasks.dto.ChangeTaskStatus;
import osipov.dev.flowspace.tasks.dto.CreateTaskRequest;
import osipov.dev.flowspace.tasks.dto.TaskResponse;
import osipov.dev.flowspace.tasks.dto.UpdateTaskRequest;

@WebMvcTest(TasksController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
public class TaskControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TasksService taskService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser
    void shouldCreateTaskSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        TaskResponse response = new TaskResponse(taskId, "Test title", "Test description", projectId, null,
                TasksPriority.MEDIUM, TasksStatus.IN_PROGRESS,
                OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC),
                userId, OffsetDateTime.now(),
                OffsetDateTime.now());

        when(taskService.createTask(
                eq(projectId),
                any(CreateTaskRequest.class))).thenReturn(response);

        mockMvc.perform(
                post("/api/projects/{projectId}/tasks", projectId).contentType(MediaType.APPLICATION_JSON).content("""
                            {
                                "title": "Test title",
                                "description": "Test description",
                                "priority": "MEDIUM",
                                "dueDate": "2026-12-16T18:00:00+03:00"
                            }
                        """)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.title").value("Test title"));

        ArgumentCaptor<CreateTaskRequest> captor = ArgumentCaptor.forClass(CreateTaskRequest.class);

        verify(taskService).createTask(eq(projectId), captor.capture());

        assertThat(captor.getValue().title()).isEqualTo("Test title");
        assertThat(captor.getValue().description()).isEqualTo("Test description");
        assertThat(captor.getValue().priority()).isEqualTo(TasksPriority.MEDIUM);
    }

    @Test
    @WithMockUser
    void shouldGetTasksSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        List<TaskResponse> response = List
                .of(new TaskResponse(taskId, "Test title", "Test description", projectId, null,
                        TasksPriority.MEDIUM, TasksStatus.IN_PROGRESS,
                        OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC),
                        userId, OffsetDateTime.now(),
                        OffsetDateTime.now()));

        when(taskService.getTasks(eq(projectId))).thenReturn(response);

        mockMvc.perform(
                get("/api/projects/{projectId}/tasks", projectId).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(taskId.toString()))
                .andExpect(jsonPath("$[0].title").value("Test title"));

        verify(taskService).getTasks(eq(projectId));
    }

    @Test
    @WithMockUser
    void shouldGetTaskByIdSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        TaskResponse response = new TaskResponse(taskId, "Test title", "Test description", projectId, null,
                TasksPriority.MEDIUM, TasksStatus.IN_PROGRESS,
                OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC),
                userId, OffsetDateTime.now(),
                OffsetDateTime.now());

        when(taskService.getTaskById(
                eq(projectId),
                eq(taskId))).thenReturn(response);

        mockMvc.perform(
                get("/api/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.title").value("Test title"));

        verify(taskService).getTaskById(eq(projectId), eq(taskId));

    }

    @Test
    @WithMockUser
    void shouldReturnUpdatedTaskSuccessfully() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();

        TaskResponse response = new TaskResponse(
                taskId,
                "Updated title",
                "Updated description",
                projectId,
                null,
                TasksPriority.MEDIUM,
                TasksStatus.IN_PROGRESS,
                OffsetDateTime.of(2026, 12, 16, 0, 0, 0, 0, ZoneOffset.UTC),
                userId,
                OffsetDateTime.now(),
                OffsetDateTime.now());

        when(taskService.updateTask(
                eq(projectId),
                eq(taskId), any(UpdateTaskRequest.class))).thenReturn(response);

        mockMvc.perform(
                patch("/api/projects/{projectId}/tasks/{taskId}", projectId, taskId).content("""
                            {
                                "title": "Updated title",
                                        "description": "Updated description",
                                        "priority": "MEDIUM",
                                        "dueDate": "2026-12-16T18:00:00+03:00"
                            }
                        """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.title").value("Updated title"))
                .andExpect(jsonPath("$.description").value("Updated description"))
                .andExpect(jsonPath("$.priority").value("MEDIUM"));

        verify(taskService).updateTask(eq(projectId), eq(taskId), any(UpdateTaskRequest.class));
    }

    @Test
    @WithMockUser
    void shouldDeleteByIdSuccessfully() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        mockMvc.perform(
                delete("/api/projects/{projectId}/tasks/{taskId}", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(taskService).delete(eq(projectId), eq(taskId));
    }

    @Test
    @WithMockUser
    void shouldChangeStatusSuccessfully() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        TaskResponse response = new TaskResponse(taskId, "Test title", "Test description", projectId, userId,
                TasksPriority.MEDIUM, TasksStatus.DONE, OffsetDateTime.now(), userId, OffsetDateTime.now(),
                OffsetDateTime.now());

        when(taskService.changeTaskStatus(any(ChangeTaskStatus.class), eq(projectId), eq(taskId))).thenReturn(response);

        mockMvc.perform(
                post("/api/projects/{projectId}/tasks/{taskId}/status", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                    {
                                        "status": "DONE"
                                    }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.status").value("DONE"));
        verify(taskService).changeTaskStatus(any(ChangeTaskStatus.class), eq(projectId), eq(taskId));
    }

    @Test
    @WithMockUser
    void shouldAssignedTaskSuccessfully() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID assignId = UUID.randomUUID();

        TaskResponse response = new TaskResponse(taskId, "Test title", "Test description", projectId, assignId,
                TasksPriority.MEDIUM, TasksStatus.DONE, OffsetDateTime.now(), userId, OffsetDateTime.now(),
                OffsetDateTime.now());

        when(taskService.assignTask(any(AssignTaskRequest.class), eq(projectId), eq(taskId))).thenReturn(response);

        mockMvc.perform(
                post("/api/projects/{projectId}/tasks/{taskId}/assign", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                    {
                                        "assigneeId": "%s"
                                    }
                                """.formatted(assignId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(taskId.toString()))
                .andExpect(jsonPath("$.assigneeId").value(assignId.toString()));
        verify(taskService).assignTask(any(AssignTaskRequest.class), eq(projectId), eq(taskId));
    }

}
