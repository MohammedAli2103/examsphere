package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class UnauthorizedAccessException extends BaseDomainException {

    public UnauthorizedAccessException(String message) {
        super(HttpStatus.FORBIDDEN, "ACCESS_DENIED", message);
    }
}
