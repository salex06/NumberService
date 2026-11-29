package github.salex9206.exception;

import java.util.UUID;

public class CommentNotFoundException extends RuntimeException {
    public CommentNotFoundException(UUID id) { super("Comment not found: " + id); }
}