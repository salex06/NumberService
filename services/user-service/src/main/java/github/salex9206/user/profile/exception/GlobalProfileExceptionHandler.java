package github.salex9206.user.profile.exception;

import github.salex9206.shared.web.error.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalProfileExceptionHandler {
    @ExceptionHandler(UserProfileNotFoundException.class)
    public ResponseEntity<?> handleInvalidNumber(UserProfileNotFoundException e) {
        return handle(e.getMessage(), HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<?> handle(String message, HttpStatus code) {
        ErrorResponse resp = new ErrorResponse(code.value(), message);

        return new ResponseEntity<>(resp, code);
    }
}
