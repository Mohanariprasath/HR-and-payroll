package com.workpulse.erp.common.exception;

/**
 * Thrown when an operation conflicts with existing state (such as a duplicate SKU, email,
 * or order reservation). Mapped to HTTP 409 Conflict.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
