package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends BaseDomainException {

    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", message);
    }

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                resourceName + " not found with identifier: " + identifier);
    }
}
