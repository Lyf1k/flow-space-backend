package osipov.dev.flowspace.project.exceptions;

public class InsufficientProjectRoleException extends RuntimeException {
    public InsufficientProjectRoleException() {
        super("Only project owners or admins can perform the action");
    }
}
