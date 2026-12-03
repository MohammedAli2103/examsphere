package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class AttemptExpiredException extends BaseDomainException {

    public AttemptExpiredException(String message) {
        super(HttpStatus.GONE, "ATTEMPT_EXPIRED", message);
    }
}
