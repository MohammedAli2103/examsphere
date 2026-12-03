package com.examsphere.modules.execution.controller;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.service.ExamExecutionEngine;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student/exams")
@PreAuthorize("hasRole('STUDENT')")
public class StudentExamController {

    private final ExaminationService examinationService;
    private final ExaminationRepository examinationRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamExecutionEngine executionEngine;

    public StudentExamController(ExaminationService examinationService,
                                 ExaminationRepository examinationRepository,
                                 ExamAttemptRepository attemptRepository,
                                 ExamExecutionEngine executionEngine) {
        this.examinationService = examinationService;
        this.examinationRepository = examinationRepository;
        this.attemptRepository = attemptRepository;
        this.executionEngine = executionEngine;
    }

    @GetMapping
    public String listExams(Authentication authentication, Model model) {
        String username = authentication.getName();
        var exams = examinationService.listEligibleExamsForStudent(username);
        var attempts = attemptRepository.findByStudentUserUsernameIgnoreCaseOrderByStartedAtDesc(username);
        Map<Long, ExamAttempt> attemptsByExamId = attempts.stream()
                .collect(Collectors.toMap(a -> a.getExamination().getId(), Function.identity(), (a, b) -> a));

        model.addAttribute("exams", exams);
        model.addAttribute("attempts", attempts);
        model.addAttribute("attemptsByExamId", attemptsByExamId);
        return "student/exams";
    }

    @GetMapping("/{examId}/instructions")
    public String examInstructions(@PathVariable Long examId, Authentication authentication, Model model) {
        Examination exam = examinationRepository.findWithDetailsById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination", examId));
        examinationService.verifyStudentEligibility(authentication.getName(), exam);
        model.addAttribute("exam", exam);
        model.addAttribute("existingAttempt",
                attemptRepository.findByExaminationIdAndStudentUserUsernameIgnoreCase(
                        examId, authentication.getName()).orElse(null));
        return "student/exam-instructions";
    }

    @PostMapping("/{examId}/start")
    public String startOrResumeExam(@PathVariable Long examId,
                                    Authentication authentication,
                                    HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        ExamAttempt attempt = executionEngine.startOrResumeAttempt(
                examId,
                authentication.getName(),
                request.getRemoteAddr(),
                session.getId()
        );
        return "redirect:/student/exams/attempt/" + attempt.getId();
    }

    @GetMapping("/attempt/{attemptId}")
    public String runExam(@PathVariable Long attemptId, Authentication authentication, Model model) {
        ExamExecutionEngine.AttemptRunnerState state = executionEngine.loadAttemptRunnerState(
                attemptId, authentication.getName());
        model.addAttribute("runnerState", state);
        model.addAttribute("attempt", state.attempt());
        model.addAttribute("exam", state.attempt().getExamination());
        model.addAttribute("policy", state.attempt().getExamination().getSecurityPolicy());
        model.addAttribute("questions", state.questions());
        model.addAttribute("remainingSeconds", state.remainingSeconds());
        return "student/exam-attempt";
    }

    @PostMapping("/attempt/{attemptId}/submit")
    public String submitExam(@PathVariable Long attemptId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        ExamAttempt submitted = executionEngine.submitAttempt(attemptId, authentication.getName());
        redirectAttributes.addFlashAttribute("successMessage",
                "Examination submitted (" + submitted.getStatus().name() + ").");
        return "redirect:/student/exams";
    }
}
