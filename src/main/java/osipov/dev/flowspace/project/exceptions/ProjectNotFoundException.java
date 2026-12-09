package osipov.dev.flowspace.project.exceptions;

public class ProjectNotFoundException extends RuntimeException {

    public ProjectNotFoundException() {
        super("Project not found");
    }

}
