package com.examsphere.modules.execution.controller;

import com.examsphere.common.dto.ApiResponse;
import com.examsphere.modules.examsecurity.enums.SecurityEventType;
import com.examsphere.modules.examsecurity.service.ExamSecurityEngine;
import com.examsphere.modules.execution.service.ExamExecutionEngine;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Set;

@RestController
@RequestMapping("/api/student/exam-attempts/{attemptId}")
@PreAuthorize("hasRole('STUDENT')")
public class StudentExamApiController {

    public record SaveAnswerPayload(
            @NotNull Long questionId,
            Set<Long> selectedOptionIds,
            String descriptiveText,
            boolean markedForReview
    ) {
    }

    public record SaveAnswerResponse(Instant savedAt, Long questionId) {
    }

    public record SecuritySignalPayload(
            @NotNull SecurityEventType eventType,
            String clientTimestamp,
            String details
    ) {
    }

    private final ExamExecutionEngine executionEngine;
    private final ExamSecurityEngine securityEngine;

    public StudentExamApiController(ExamExecutionEngine executionEngine,
                                    ExamSecurityEngine securityEngine) {
        this.executionEngine = executionEngine;
        this.securityEngine = securityEngine;
    }

    @PostMapping("/answers")
    public ApiResponse<SaveAnswerResponse> saveAnswer(@PathVariable Long attemptId,
                                                      @Valid @RequestBody SaveAnswerPayload payload,
                                                      Authentication authentication,
                                                      HttpServletRequest request) {
        Instant savedAt = executionEngine.saveAnswer(
                attemptId,
                authentication.getName(),
                payload.questionId(),
                payload.selectedOptionIds(),
                payload.descriptiveText(),
                payload.markedForReview(),
                request.getRemoteAddr()
        );
        return ApiResponse.ok("Answer saved", new SaveAnswerResponse(savedAt, payload.questionId()));
    }

    @PostMapping("/security-events")
    public ApiResponse<ExamSecurityEngine.TelemetryResponse> recordSecuritySignal(
            @PathVariable Long attemptId,
            @Valid @RequestBody SecuritySignalPayload payload,
            Authentication authentication,
            HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        String sessionId = session == null ? null : session.getId();
        ExamSecurityEngine.TelemetryResponse response = securityEngine.processSignal(
                attemptId,
                authentication.getName(),
                payload.eventType(),
                payload.clientTimestamp(),
                payload.details(),
                request.getRemoteAddr(),
                sessionId
        );
        return ApiResponse.ok("Telemetry processed", response);
    }
}
