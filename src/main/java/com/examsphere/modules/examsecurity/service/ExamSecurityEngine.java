package com.examsphere.modules.examsecurity.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.examsecurity.entity.SecurityEvent;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.enums.SecurityEventType;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.service.AttemptLockManager;
import com.examsphere.security.SessionTrackingService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Dedicated ExamSecurityEngine evaluating client telemetry and server-observed signals
 * against configurable {@link SecurityPolicy} thresholds without trusting client scores.
 */
@Service
public class ExamSecurityEngine {

    public record TelemetryResponse(
            int violationScore,
            int warningCount,
            boolean warningIssued,
            boolean autoSubmitted,
            String message
    ) {
    }

    private final ExamAttemptRepository attemptRepository;
    private final SecurityEventRepository eventRepository;
    private final AttemptLockManager lockManager;
    private final SessionTrackingService sessionTrackingService;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditService auditService;
    private final List<ViolationRule> violationRules;

    public ExamSecurityEngine(ExamAttemptRepository attemptRepository,
                              SecurityEventRepository eventRepository,
                              AttemptLockManager lockManager,
                              SessionTrackingService sessionTrackingService,
                              ApplicationEventPublisher eventPublisher,
                              AuditService auditService) {
        this.attemptRepository = attemptRepository;
        this.eventRepository = eventRepository;
        this.lockManager = lockManager;
        this.sessionTrackingService = sessionTrackingService;
        this.eventPublisher = eventPublisher;
        this.auditService = auditService;
        this.violationRules = List.of(
                (type, policy) -> type == SecurityEventType.TAB_SWITCH && policy.isTrackTabSwitch() ? type.getDefaultWeight() : 0,
                (type, policy) -> type == SecurityEventType.FOCUS_LOSS && policy.isTrackFocusLoss() ? type.getDefaultWeight() : 0,
                (type, policy) -> type == SecurityEventType.FULLSCREEN_EXIT && policy.isEnforceFullscreen() ? type.getDefaultWeight() : 0,
                (type, policy) -> (type == SecurityEventType.COPY_ATTEMPT || type == SecurityEventType.PASTE_ATTEMPT)
                        && policy.isTrackCopyPaste() ? type.getDefaultWeight() : 0,
                (type, policy) -> type == SecurityEventType.DEVTOOLS_SIGNAL && policy.isTrackDevToolsSignals() ? type.getDefaultWeight() : 0,
                (type, policy) -> (type == SecurityEventType.DUPLICATE_EXAM_SESSION
                        || type == SecurityEventType.CONCURRENT_LOGIN
                        || type == SecurityEventType.RAPID_ANSWERING) ? type.getDefaultWeight() : 0,
                (type, policy) -> type == SecurityEventType.IP_ADDRESS_CHANGED && policy.isIpChangeAlert() ? type.getDefaultWeight() : 0
        );
    }

    @Transactional
    public TelemetryResponse processSignal(Long attemptId,
                                           String studentUsername,
                                           SecurityEventType eventType,
                                           String clientTimestamp,
                                           String details,
                                           String observedIp,
                                           String sessionId) {
        return lockManager.executeWithLock(attemptId, () -> {
            ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                    .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));

            if (!attempt.getStudent().getUser().getUsername().equalsIgnoreCase(studentUsername)) {
                throw new UnauthorizedAccessException("Attempt ownership verification failed.");
            }
            if (!attempt.isInProgress()) {
                return new TelemetryResponse(
                        attempt.getViolationScore(),
                        attempt.getWarningCount(),
                        false,
                        true,
                        "Examination attempt is already closed (" + attempt.getStatus() + ")."
                );
            }

            Instant now = Instant.now();
            SecurityPolicy policy = attempt.getExamination().getSecurityPolicy();

            if (eventType == SecurityEventType.HEARTBEAT) {
                handleHeartbeatChecks(attempt, policy, observedIp, sessionId, now);
                return new TelemetryResponse(
                        attempt.getViolationScore(),
                        attempt.getWarningCount(),
                        false,
                        false,
                        "Heartbeat recorded."
                );
            }

            int points = computeServerWeight(eventType, policy);
            persistEvent(attempt, eventType, points, now, clientTimestamp, observedIp, details);

            attempt.addViolationPoints(points, policy.getWarningThreshold());
            boolean warningIssued = points > 0 && attempt.getViolationScore() >= policy.getWarningThreshold();
            boolean shouldAutoSubmit = attempt.getViolationScore() >= policy.getAutoSubmitThreshold();

            if (shouldAutoSubmit) {
                auditService.log(studentUsername, "EXAM_POLICY_AUTO_SUBMIT", "ExamAttempt",
                        String.valueOf(attemptId),
                        "Auto-submitting attempt after reaching violation threshold "
                                + attempt.getViolationScore() + "/" + policy.getAutoSubmitThreshold(),
                        observedIp);
                eventPublisher.publishEvent(new PolicyAutoSubmitEvent(
                        attemptId, "Security violation threshold reached."));
            }

            String msg = shouldAutoSubmit
                    ? "Maximum security policy threshold reached. Exam is being submitted."
                    : (warningIssued
                            ? "Warning: Security policy notice recorded (" + attempt.getViolationScore() + "/" + policy.getAutoSubmitThreshold() + ")."
                            : "Signal logged.");

            return new TelemetryResponse(
                    attempt.getViolationScore(),
                    attempt.getWarningCount(),
                    warningIssued,
                    shouldAutoSubmit,
                    msg
            );
        });
    }

    @Transactional
    public void checkRapidAnswering(ExamAttempt attempt, Instant now, String observedIp) {
        SecurityPolicy policy = attempt.getExamination().getSecurityPolicy();
        if (policy.isDetectRapidAnswering() && attempt.getLastAnswerSavedAt() != null) {
            long elapsedMs = Duration.between(attempt.getLastAnswerSavedAt(), now).toMillis();
            if (elapsedMs >= 0 && elapsedMs < policy.getMinAnswerIntervalMs()) {
                int weight = SecurityEventType.RAPID_ANSWERING.getDefaultWeight();
                persistEvent(attempt, SecurityEventType.RAPID_ANSWERING, weight, now, null, observedIp,
                        "Answer cadence " + elapsedMs + "ms (< " + policy.getMinAnswerIntervalMs() + "ms)");
                attempt.addViolationPoints(weight, policy.getWarningThreshold());
            }
        }
        attempt.recordAnswerSaved(now);
    }

    private void handleHeartbeatChecks(ExamAttempt attempt,
                                       SecurityPolicy policy,
                                       String observedIp,
                                       String sessionId,
                                       Instant now) {
        if (attempt.getLastHeartbeatAt() != null) {
            long gapSec = Duration.between(attempt.getLastHeartbeatAt(), now).getSeconds();
            if (gapSec > (policy.getHeartbeatIntervalSec() * 3L)) {
                // Network interruptions are logged non-punitively (weight 0) and preserved for recovery.
                persistEvent(attempt, SecurityEventType.NETWORK_INTERRUPTION, 0, now, null, observedIp,
                        "Heartbeat gap of " + gapSec + "s detected; saved answers preserved.");
            }
        }

        if (policy.isIpChangeAlert()
                && observedIp != null && attempt.getInitialIp() != null
                && !observedIp.equals(attempt.getLastKnownIp())) {
            int weight = SecurityEventType.IP_ADDRESS_CHANGED.getDefaultWeight();
            persistEvent(attempt, SecurityEventType.IP_ADDRESS_CHANGED, weight, now, null, observedIp,
                    "Observed IP changed from " + attempt.getLastKnownIp() + " to " + observedIp);
            attempt.addViolationPoints(weight, policy.getWarningThreshold());
        }

        if (sessionId != null && attempt.getActiveSessionId() != null
                && !sessionId.equals(attempt.getActiveSessionId())) {
            int weight = SecurityEventType.DUPLICATE_EXAM_SESSION.getDefaultWeight();
            persistEvent(attempt, SecurityEventType.DUPLICATE_EXAM_SESSION, weight, now, null, observedIp,
                    "Attempt accessed from a different HTTP session.");
            attempt.addViolationPoints(weight, policy.getWarningThreshold());
        } else if (sessionTrackingService.hasConcurrentSessions(attempt.getStudent().getUser().getUsername())) {
            int weight = SecurityEventType.CONCURRENT_LOGIN.getDefaultWeight();
            persistEvent(attempt, SecurityEventType.CONCURRENT_LOGIN, weight, now, null, observedIp,
                    "Multiple active login sessions detected for student.");
            attempt.addViolationPoints(weight, policy.getWarningThreshold());
        }

        attempt.updateHeartbeat(observedIp, sessionId, now);

        if (attempt.getViolationScore() >= policy.getAutoSubmitThreshold()) {
            eventPublisher.publishEvent(new PolicyAutoSubmitEvent(
                    attempt.getId(), "Security violation threshold reached during heartbeat."));
        }
    }

    private int computeServerWeight(SecurityEventType eventType, SecurityPolicy policy) {
        return violationRules.stream()
                .mapToInt(rule -> rule.evaluatePoints(eventType, policy))
                .sum();
    }

    private void persistEvent(ExamAttempt attempt,
                              SecurityEventType eventType,
                              int weight,
                              Instant occurredAt,
                              String clientTimestamp,
                              String observedIp,
                              String details) {
        eventRepository.save(new SecurityEvent(
                attempt, eventType, eventType.getSeverity(), weight, occurredAt, clientTimestamp, observedIp, details
        ));
    }
}
