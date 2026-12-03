package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Abstract root of all ExamSphere business exceptions carrying HTTP status and structured error code.
 */
public abstract class BaseDomainException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    protected BaseDomainException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    protected BaseDomainException(HttpStatus status, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
