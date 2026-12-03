package com.examsphere.modules.execution.service;

import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Background scheduler task enforcing server-authoritative exam deadlines.
 */
@Component
public class ExamTimeoutMonitorTask {

    private static final Logger log = LoggerFactory.getLogger(ExamTimeoutMonitorTask.class);

    private final ExamAttemptRepository attemptRepository;
    private final ExamExecutionEngine executionEngine;

    public ExamTimeoutMonitorTask(ExamAttemptRepository attemptRepository,
                                  ExamExecutionEngine executionEngine) {
        this.attemptRepository = attemptRepository;
        this.executionEngine = executionEngine;
    }

    @Scheduled(fixedDelayString = "${examsphere.exam.timeout-check-interval-ms:15000}")
    public void sweepExpiredAttempts() {
        List<ExamAttempt> expired = attemptRepository.findByStatusAndExpiresAtBefore(
                AttemptStatus.IN_PROGRESS, Instant.now());
        for (ExamAttempt attempt : expired) {
            try {
                executionEngine.autoSubmitExpiredAttempt(attempt.getId());
            } catch (Exception ex) {
                log.error("Failed to auto-submit expired attempt #{}", attempt.getId(), ex);
            }
        }
    }
}
