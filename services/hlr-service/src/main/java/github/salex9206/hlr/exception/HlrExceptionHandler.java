package github.salex9206.hlr.exception;

import github.salex9206.hlr.exception.SubscriberNotFoundException;
import github.salex9206.hlr.exception.UnsupportedCountryException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice
public class HlrExceptionHandler {

    @ExceptionHandler(UnsupportedCountryException.class)
    public ProblemDetail unsupportedCountry(UnsupportedCountryException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        pd.setType(URI.create("https://api.example.com/errors/unsupported-country"));
        pd.setTitle("Unsupported country");
        return pd;
    }

    @ExceptionHandler(SubscriberNotFoundException.class)
    public ProblemDetail notFound(SubscriberNotFoundException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        pd.setType(URI.create("https://api.example.com/errors/subscriber-not-found"));
        pd.setTitle("Subscriber not found");
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail validation(MethodArgumentNotValidException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed");
        pd.setType(URI.create("https://api.example.com/errors/validation"));
        pd.setTitle("Validation failed");
        pd.setProperty("errors", e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage()).toList());
        return pd;
    }
}