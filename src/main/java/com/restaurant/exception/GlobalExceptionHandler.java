package com.restaurant.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Centralised exception-to-HTTP mapping for the REST API.
 *
 * <p>Uses Spring 6's {@link ProblemDetail} (RFC 7807 Problem Details) for structured,
 * machine-readable error responses. All controllers can throw domain exceptions freely;
 * this class intercepts them before they reach the client.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles entity-not-found scenarios → {@code 404 Not Found}.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleResourceNotFound(ResourceNotFoundException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        detail.setTitle("Resource Not Found");
        detail.setProperty("timestamp", Instant.now());
        return detail;
    }

    /**
     * Handles domain business-rule violations → {@code 422 Unprocessable Entity}.
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
        detail.setTitle("Business Rule Violation");
        detail.setProperty("timestamp", Instant.now());
        return detail;
    }

    /**
     * Handles Bean Validation failures (e.g., blank name, null price) → {@code 400 Bad Request}.
     * Collects all field errors into a map so the client knows exactly what to fix.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        FieldError::getField,
                        fe -> fe.getDefaultMessage() != null ? fe.getDefaultMessage() : "invalid value",
                        (a, b) -> a   // keep first error per field
                ));

        ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "One or more fields failed validation");
        detail.setTitle("Validation Failed");
        detail.setProperty("fieldErrors", fieldErrors);
        detail.setProperty("timestamp", Instant.now());
        return detail;
    }

    /**
     * Catch-all for unexpected errors → {@code 500 Internal Server Error}.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleGeneric(Exception ex) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
        detail.setTitle("Internal Server Error");
        detail.setProperty("timestamp", Instant.now());
        // Log the real message server-side only — never expose stack traces to clients
        detail.setProperty("internalMessage", ex.getMessage());
        return detail;
    }
}
