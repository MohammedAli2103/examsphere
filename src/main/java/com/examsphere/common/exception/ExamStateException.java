package com.examsphere.common.exception;

import org.springframework.http.HttpStatus;

public class ExamStateException extends BaseDomainException {

    public ExamStateException(String message) {
        super(HttpStatus.CONFLICT, "INVALID_EXAM_STATE", message);
    }
}
