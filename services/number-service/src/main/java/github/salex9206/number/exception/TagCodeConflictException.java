package github.salex9206.number.exception;

public class TagCodeConflictException extends RuntimeException {
    public TagCodeConflictException(String code) { super("Tag with code '" + code + "' already exists"); }
}