package osipov.dev.flowspace.comments;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import osipov.dev.flowspace.comments.dto.CommentResponse;
import osipov.dev.flowspace.comments.dto.CreateCommentRequest;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks/{taskId}/comments")
public class CommentsController {

    private final CommentsService commentsService;

    public CommentsController(CommentsService commentsService) {
        this.commentsService = commentsService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(@PathVariable("projectId") UUID projectId, @PathVariable("taskId") UUID taskId,
            @RequestBody @Valid CreateCommentRequest request) {

        return commentsService.createComment(projectId, taskId, request);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<CommentResponse> getComments(@PathVariable("projectId") UUID projectId,
            @PathVariable("taskId") UUID taskId) {
        return commentsService.getAllComments(projectId, taskId);
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(@PathVariable("projectId") UUID projectId, @PathVariable("taskId") UUID taskId,
            @PathVariable("commentId") UUID commentId) {

        commentsService.deleteComment(projectId, taskId, commentId);
    }

}
