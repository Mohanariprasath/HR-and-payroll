package com.workpulse.erp.common.exception;

/**
 * Thrown when a requested entity (user, warehouse, product, reservation, etc.) does not exist.
 * Mapped to HTTP 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
