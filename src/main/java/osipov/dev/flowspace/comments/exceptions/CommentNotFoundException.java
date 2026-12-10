package osipov.dev.flowspace.comments.exceptions;

public class CommentNotFoundException extends RuntimeException {

    public CommentNotFoundException() {
        super("Not found comment");
    }

}
