package osipov.dev.flowspace.project.exceptions;

public class ProjectMemberAlreadyExistsException extends RuntimeException {

    public ProjectMemberAlreadyExistsException() {
        super("User already a member of this project");
    }

}
