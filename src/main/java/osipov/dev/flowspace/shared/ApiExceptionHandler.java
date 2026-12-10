package osipov.dev.flowspace.shared;

import org.springframework.security.authentication.BadCredentialsException;

import osipov.dev.flowspace.comments.exceptions.CommentNotFoundException;
import osipov.dev.flowspace.project.exceptions.InsufficientProjectRoleException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberAlreadyExistsException;
import osipov.dev.flowspace.project.exceptions.ProjectMemberNotFoundException;
import osipov.dev.flowspace.project.exceptions.ProjectNotFoundException;
import osipov.dev.flowspace.project.exceptions.UserNotFoundException;
import osipov.dev.flowspace.tasks.exceptions.TaskNotFoundException;
import osipov.dev.flowspace.user.exception.EmailAlreadyExistsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ProblemDetail handleEmailAlreadyExists(
            EmailAlreadyExistsException exception) {
        return createProblem(HttpStatus.CONFLICT, exception.getMessage(), "EMAIL_ALREADY_EXISTS");
    }

    @ExceptionHandler(ProjectMemberNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleProjectMemberNotFound(
            ProjectMemberNotFoundException exception) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Conflict");
        problem.setProperty("code", "PROJECT_MEMBER_NOT_FOUND");
        return createProblem(HttpStatus.NOT_FOUND, exception.getMessage(), "PROJECT_MEMBER_NOT_FOUND");
    }

    @ExceptionHandler(UserNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleUserNotFound(
            UserNotFoundException exception) {
        return createProblem(HttpStatus.NOT_FOUND, exception.getMessage(), "USER_NOT_FOUND");
    }

    @ExceptionHandler(ProjectNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleProjectNotFound(
            ProjectNotFoundException exception) {
        return createProblem(HttpStatus.NOT_FOUND, exception.getMessage(), "PROJECT_NOT_FOUND");
    }

    @ExceptionHandler(InsufficientProjectRoleException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ProblemDetail handleInsufficientProjectRole(
            InsufficientProjectRoleException exception) {
        return createProblem(HttpStatus.FORBIDDEN, exception.getMessage(), "INSUFFICIENT_PROJECT_ROLE");
    }

    @ExceptionHandler(ProjectMemberAlreadyExistsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ProblemDetail handleProjectMemberAlreadyExists(
            ProjectMemberAlreadyExistsException exception) {
        return createProblem(HttpStatus.CONFLICT, exception.getMessage(), "PROJECT_MEMBER_ALREADY_EXISTS");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ProblemDetail handleBadCredentials(BadCredentialsException exception) {
        return createProblem(HttpStatus.UNAUTHORIZED, "Invalid email or password", "INVALID_CREDENTIALS");
    }

    @ExceptionHandler(TaskNotFoundException.class)
    public ProblemDetail handleTaskNotFound(TaskNotFoundException exception) {
        return createProblem(HttpStatus.NOT_FOUND, exception.getMessage(), "TASK_NOT_FOUND");
    }

    @ExceptionHandler(CommentNotFoundException.class)
    public ProblemDetail handleCommentNotFound(CommentNotFoundException exception) {
        return createProblem(HttpStatus.NOT_FOUND, exception.getMessage(), "COMMENT_NOT_FOUND");
    }

    private ProblemDetail createProblem(
            HttpStatus status,
            String message, String code) {

        var problem = ProblemDetail.forStatusAndDetail(status, message);
        problem.setProperty("code", code);
        return problem;

    }
}