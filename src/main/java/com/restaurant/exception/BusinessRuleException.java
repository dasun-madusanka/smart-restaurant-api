package com.restaurant.exception;

/**
 * Thrown when a request violates a domain business rule (e.g., ordering a menu item
 * that is currently unavailable, or attempting an invalid status transition).
 * Maps to HTTP 422 Unprocessable Entity via {@link GlobalExceptionHandler}.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
