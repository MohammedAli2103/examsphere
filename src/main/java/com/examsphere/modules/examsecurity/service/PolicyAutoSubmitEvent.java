package com.examsphere.modules.examsecurity.service;

public record PolicyAutoSubmitEvent(Long attemptId, String reason) {
}
