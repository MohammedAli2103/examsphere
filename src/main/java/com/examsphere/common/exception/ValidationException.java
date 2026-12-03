package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class ValidationException extends BaseDomainException {

    public ValidationException(String message) {
        super(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", message);
    }
}
