package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class PolicyViolationException extends BaseDomainException {

    public PolicyViolationException(String message) {
        super(HttpStatus.FORBIDDEN, "SECURITY_POLICY_VIOLATION", message);
    }
}
