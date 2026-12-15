package com.workpulse.erp.common.exception;

/**
 * Thrown when a request breaks an ERP domain rule (for example, issuing more stock than available
 * or transferring to the same warehouse). Mapped to HTTP 400 Bad Request.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
