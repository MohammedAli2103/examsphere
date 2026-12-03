package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class DuplicateResourceException extends BaseDomainException {

    public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", message);
    }
}
