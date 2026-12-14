package osipov.dev.flowspace.comments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import java.time.OffsetDateTime;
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
import osipov.dev.flowspace.comments.dto.CommentResponse;
import osipov.dev.flowspace.comments.dto.CreateCommentRequest;

@WebMvcTest(CommentsController.class)
@Import({ SecurityConfig.class, JwtAuthenticationFilter.class, RestAuthenticationEntryPoint.class })
public class CommentsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentsService commentsService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser
    void shouldCreateComment() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.now();

        CommentResponse response = new CommentResponse(commentId, userId, "Test", "Hello world!", createdAt);

        when(commentsService.createComment(eq(projectId), eq(taskId), any(CreateCommentRequest.class)))
                .thenReturn(response);

        mockMvc.perform(
                post("/api/projects/{projectId}/tasks/{taskId}/comments", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                    {
                                        "content": "Hello world!"
                                    }
                                """))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(commentId.toString()))
                .andExpect(jsonPath("$.content").value("Hello world!"));

        ArgumentCaptor<CreateCommentRequest> captor = ArgumentCaptor.forClass(CreateCommentRequest.class);

        verify(commentsService).createComment(eq(projectId), eq(taskId), captor.capture());

        assertThat(captor.getValue().content()).isEqualTo("Hello world!");
    }

    @Test
    @WithMockUser
    void shouldReturnAllCommentsByProjectAndTaskId() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();
        OffsetDateTime createdAt = OffsetDateTime.now();

        List<CommentResponse> response = List
                .of(new CommentResponse(commentId, userId, "Test", "Hello world!", createdAt));

        when(commentsService.getAllComments(eq(projectId), eq(taskId)))
                .thenReturn(response);

        mockMvc.perform(
                get("/api/projects/{projectId}/tasks/{taskId}/comments", projectId, taskId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(commentId.toString()))
                .andExpect(jsonPath("$[0].content").value("Hello world!"));

        verify(commentsService).getAllComments(eq(projectId), eq(taskId));
    }

    @Test
    @WithMockUser
    void shouldDeleteComment() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID commentId = UUID.randomUUID();

        mockMvc.perform(
                delete("/api/projects/{projectId}/tasks/{taskId}/comments/{commentId}", projectId, taskId, commentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent()).andExpect(content().string(""));

        verify(commentsService).deleteComment(eq(projectId), eq(taskId), eq(commentId));
    }
}
