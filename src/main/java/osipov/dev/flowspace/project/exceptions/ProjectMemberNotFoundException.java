package osipov.dev.flowspace.project.exceptions;

public class ProjectMemberNotFoundException extends RuntimeException {

    public ProjectMemberNotFoundException() {
        super("User is not a member of this project");
    }

}
