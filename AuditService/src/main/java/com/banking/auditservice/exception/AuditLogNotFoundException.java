package com.banking.auditservice.exception;

public class AuditLogNotFoundException extends RuntimeException {

    public AuditLogNotFoundException(String message) {
        super(message);
    }

    public AuditLogNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
