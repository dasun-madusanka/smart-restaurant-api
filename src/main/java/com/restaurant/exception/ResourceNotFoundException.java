package com.restaurant.exception;

/**
 * Thrown when a requested entity (Customer, MenuItem, RestaurantOrder) is not found
 * in the database. Maps to HTTP 404 Not Found via {@link GlobalExceptionHandler}.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resourceName, Long id) {
        super(String.format("%s with id %d was not found", resourceName, id));
    }
}
