package com.examsphere.modules.examsecurity.controller;

import com.examsphere.common.dto.ApiResponse;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.Instant;
import java.util.List;

@Controller
@RequestMapping("/faculty/monitoring")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyMonitoringController {

    public record LiveAttemptRow(
            Long attemptId,
            String rollNumber,
            String studentName,
            String status,
            long remainingSeconds,
            int violationScore,
            int warningCount,
            String lastKnownIp,
            Instant lastHeartbeatAt
    ) {
    }

    private final ExaminationService examinationService;
    private final ExamAttemptRepository attemptRepository;
    private final SecurityEventRepository eventRepository;

    public FacultyMonitoringController(ExaminationService examinationService,
                                       ExamAttemptRepository attemptRepository,
                                       SecurityEventRepository eventRepository) {
        this.examinationService = examinationService;
        this.attemptRepository = attemptRepository;
        this.eventRepository = eventRepository;
    }

    @GetMapping
    public String monitoringOverview(Authentication authentication, Model model) {
        List<Examination> exams = examinationService.listFacultyExams(authentication.getName());
        model.addAttribute("exams", exams);
        return "faculty/monitoring";
    }

    @GetMapping("/{examId}")
    public String monitorExam(@PathVariable Long examId, Authentication authentication, Model model) {
        Examination exam = examinationService.getOwnedExam(authentication.getName(), examId);
        Instant now = Instant.now();
        List<ExamAttempt> attempts = attemptRepository.findByExaminationIdOrderByStartedAtDesc(examId);
        List<LiveAttemptRow> rows = attempts.stream()
                .map(a -> toRow(a, now))
                .toList();

        model.addAttribute("exam", exam);
        model.addAttribute("attemptRows", rows);
        model.addAttribute("activeCount", attempts.stream().filter(ExamAttempt::isInProgress).count());
        model.addAttribute("submittedCount", attempts.stream().filter(a -> !a.isInProgress()).count());
        model.addAttribute("securityEvents", eventRepository.findByAttemptExaminationIdOrderByOccurredAtDesc(examId));
        return "faculty/monitoring-detail";
    }

    @GetMapping("/{examId}/poll")
    @ResponseBody
    public ApiResponse<List<LiveAttemptRow>> pollAttempts(@PathVariable Long examId, Authentication authentication) {
        examinationService.getOwnedExam(authentication.getName(), examId);
        Instant now = Instant.now();
        List<LiveAttemptRow> rows = attemptRepository.findByExaminationIdOrderByStartedAtDesc(examId).stream()
                .map(a -> toRow(a, now))
                .toList();
        return ApiResponse.ok(rows);
    }

    private LiveAttemptRow toRow(ExamAttempt attempt, Instant now) {
        return new LiveAttemptRow(
                attempt.getId(),
                attempt.getStudent().getRollNumber(),
                attempt.getStudent().getUser().getFullName(),
                attempt.getStatus().name(),
                attempt.getRemainingSecondsAt(now),
                attempt.getViolationScore(),
                attempt.getWarningCount(),
                attempt.getLastKnownIp(),
                attempt.getLastHeartbeatAt()
        );
    }
}
