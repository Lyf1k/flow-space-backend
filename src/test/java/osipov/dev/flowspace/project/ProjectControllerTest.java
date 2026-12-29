package osipov.dev.flowspace.project;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

import osipov.dev.flowspace.auth.JwtAuthenticationFilter;
import osipov.dev.flowspace.auth.JwtService;
import osipov.dev.flowspace.auth.RestAuthenticationEntryPoint;
import osipov.dev.flowspace.auth.SecurityConfig;
import osipov.dev.flowspace.project.dto.CreateProjectRequest;
import osipov.dev.flowspace.project.dto.ProjectMemberResponse;
import osipov.dev.flowspace.project.dto.ProjectResponse;

@WebMvcTest(ProjectController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
public class ProjectControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @MockitoBean
        private ProjectService projectService;

        @MockitoBean
        private JwtService jwtService;

        @Test
        @WithMockUser
        void shouldCreateProjectSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();
                ProjectResponse expectedResponse = new ProjectResponse(projectId, "Test name", "Test description",
                                userId,
                                createdAt, 0, 0, 0, 0, false);

                when(projectService.create(any(CreateProjectRequest.class))).thenReturn(expectedResponse);

                mockMvc.perform(post("/api/projects").contentType(MediaType.APPLICATION_JSON).content("""
                                    {
                                        "name": "Test name",
                                        "description": "Test description"
                                    }
                                """)).andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").value(projectId.toString()))
                                .andExpect(jsonPath("$.name").value("Test name"))
                                .andExpect(jsonPath("$.description").value("Test description"))
                                .andExpect(jsonPath("$.createdBy").value(userId.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$.createdAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).create(any(CreateProjectRequest.class));

        }

        @Test
        @WithMockUser
        void shouldGetAllProjectsSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();
                List<ProjectResponse> expectedResponse = List.of(
                                new ProjectResponse(
                                                projectId,
                                                "Test name",
                                                "Test description",
                                                userId,
                                                createdAt, 0, 0, 0, 0, false));

                when(projectService.getAll()).thenReturn(expectedResponse);

                mockMvc.perform(get("/api/projects").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isOk())
                                .andExpect(jsonPath("$[0].id").value(projectId.toString()))
                                .andExpect(jsonPath("$[0].name").value("Test name"))
                                .andExpect(jsonPath("$[0].description").value("Test description"))
                                .andExpect(jsonPath("$[0].createdBy").value(userId.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$[0].createdAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).getAll();

        }

        @Test
        @WithMockUser
        void shouldGetProjectByIdSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();
                ProjectResponse expectedResponse = new ProjectResponse(
                                projectId,
                                "Test name",
                                "Test description",
                                userId,
                                createdAt, 0, 0, 0, 0, false);

                when(projectService.getById(any(UUID.class))).thenReturn(expectedResponse);

                mockMvc.perform(get("/api/projects/{projectId}", projectId).contentType(MediaType.APPLICATION_JSON))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(projectId.toString()))
                                .andExpect(jsonPath("$.name").value("Test name"))
                                .andExpect(jsonPath("$.description").value("Test description"))
                                .andExpect(jsonPath("$.createdBy").value(userId.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$.createdAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).getById(projectId);

        }

        @Test
        @WithMockUser
        void shouldGetProjectMembersSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();
                List<ProjectMemberResponse> expectedResponse = List
                                .of(new ProjectMemberResponse(userId, "Test", "test@example.com", ProjectRole.OWNER,
                                                createdAt));

                when(projectService.getProjectMembersByProjectId(any(UUID.class))).thenReturn(expectedResponse);

                mockMvc.perform(get("/api/projects/{projectId}/members", projectId)
                                .contentType(MediaType.APPLICATION_JSON))
                                .andExpect(jsonPath("$[0].userId").value(userId.toString()))
                                .andExpect(jsonPath("$[0].displayName").value("Test"))
                                .andExpect(jsonPath("$[0].email").value("test@example.com"))
                                .andExpect(jsonPath("$[0].role").value(ProjectRole.OWNER.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$[0].joinedAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).getProjectMembersByProjectId(projectId);

        }

        @Test
        @WithMockUser
        void shouldAddMemberToProjectSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                OffsetDateTime createdAt = OffsetDateTime.now();
                ProjectMemberResponse expectedResponse = new ProjectMemberResponse(userId, "Test", "test@example.com",
                                ProjectRole.OWNER, createdAt);

                when(projectService.addMemberToProject(any(UUID.class), anyString())).thenReturn(expectedResponse);

                mockMvc.perform(
                                post("/api/projects/{projectId}/members", projectId)
                                                .contentType(MediaType.APPLICATION_JSON).content("""
                                                                    {"email": "test@example.com"}
                                                                """))
                                .andExpect(jsonPath("$.userId").value(expectedResponse.userId().toString()))
                                .andExpect(jsonPath("$.displayName").value("Test"))
                                .andExpect(jsonPath("$.email").value("test@example.com"))
                                .andExpect(jsonPath("$.role").value(ProjectRole.OWNER.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$.joinedAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).addMemberToProject(projectId, "test@example.com");

        }

        @Test
        @WithMockUser
        void shouldUpdateProjectByIdSuccessfully() throws Exception {
                UUID userId = UUID.randomUUID();
                UUID projectId = UUID.randomUUID();
                String newName = "Test name";
                String newDescription = "Test description";
                OffsetDateTime createdAt = OffsetDateTime.now();
                ProjectResponse expectedResponse = new ProjectResponse(
                                projectId,
                                newName,
                                newDescription,
                                userId,
                                createdAt, 0, 0, 0, 0, false);

                when(projectService.updateProject(any(UUID.class), anyString(), anyString()))
                                .thenReturn(expectedResponse);

                mockMvc.perform(
                                patch("/api/projects/{projectId}", projectId).contentType(MediaType.APPLICATION_JSON)
                                                .content("""
                                                                    {
                                                                        "name": "Test name",
                                                                        "description": "Test description"
                                                                    }
                                                                """))
                                .andExpect(status().isCreated())
                                .andExpect(jsonPath("$.id").value(projectId.toString()))
                                .andExpect(jsonPath("$.name").value("Test name"))
                                .andExpect(jsonPath("$.description").value("Test description"))
                                .andExpect(jsonPath("$.createdBy").value(userId.toString()))
                                .andExpect(result -> {
                                        String actualDate = JsonPath.read(
                                                        result.getResponse().getContentAsString(),
                                                        "$.createdAt");

                                        assertThat(OffsetDateTime.parse(actualDate)).isEqualTo(createdAt);
                                });

                verify(projectService).updateProject(projectId, newName, newDescription);
        }

        @Test
        @WithMockUser
        void shouldDeleteByIdSuccessfully() throws Exception {
                UUID projectId = UUID.randomUUID();

                mockMvc.perform(
                                delete("/api/projects/{projectId}", projectId).contentType(MediaType.APPLICATION_JSON))
                                .andExpect(content().string(""));
                verify(projectService).deleteProject(projectId);
        }
}
