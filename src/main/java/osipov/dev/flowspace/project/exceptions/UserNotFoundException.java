package osipov.dev.flowspace.project.exceptions;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("User with the specified email was not found");
    }

}
