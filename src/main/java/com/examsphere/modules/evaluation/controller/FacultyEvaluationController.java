package com.examsphere.modules.evaluation.controller;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.modules.evaluation.service.EvaluationService;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.repository.StudentAnswerRepository;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.security.OwnershipGuardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/faculty/evaluations")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyEvaluationController {

    private final ExaminationService examinationService;
    private final ExamAttemptRepository attemptRepository;
    private final StudentAnswerRepository answerRepository;
    private final ExamResultRepository resultRepository;
    private final EvaluationService evaluationService;
    private final OwnershipGuardService ownershipGuard;

    public FacultyEvaluationController(ExaminationService examinationService,
                                       ExamAttemptRepository attemptRepository,
                                       StudentAnswerRepository answerRepository,
                                       ExamResultRepository resultRepository,
                                       EvaluationService evaluationService,
                                       OwnershipGuardService ownershipGuard) {
        this.examinationService = examinationService;
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.resultRepository = resultRepository;
        this.evaluationService = evaluationService;
        this.ownershipGuard = ownershipGuard;
    }

    @GetMapping
    public String evaluationQueue(Authentication authentication, Model model) {
        model.addAttribute("exams", examinationService.listFacultyExams(authentication.getName()));
        return "faculty/evaluations";
    }

    @GetMapping("/exam/{examId}")
    public String examSubmissions(@PathVariable Long examId, Authentication authentication, Model model) {
        Examination exam = examinationService.getOwnedExam(authentication.getName(), examId);
        List<ExamAttempt> attempts = attemptRepository.findByExaminationIdOrderByStartedAtDesc(examId);
        Map<Long, ExamResult> resultsByAttemptId = resultRepository
                .findByAttemptExaminationIdOrderByTotalObtainedMarksDesc(examId).stream()
                .collect(Collectors.toMap(r -> r.getAttempt().getId(), Function.identity(), (a, b) -> a));

        model.addAttribute("exam", exam);
        model.addAttribute("attempts", attempts);
        model.addAttribute("resultsByAttemptId", resultsByAttemptId);
        return "faculty/evaluation-exam";
    }

    @GetMapping("/attempt/{attemptId}")
    public String evaluateAttempt(@PathVariable Long attemptId, Authentication authentication, Model model) {
        ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
        ownershipGuard.requireFacultySubjectAccess(authentication.getName(), attempt.getExamination().getSubject().getId());

        List<StudentAnswer> answers = answerRepository.findByAttemptId(attemptId);
        ExamResult result = resultRepository.findByAttemptId(attemptId).orElse(null);

        model.addAttribute("attempt", attempt);
        model.addAttribute("answers", answers);
        model.addAttribute("result", result);
        return "faculty/evaluation-attempt";
    }

    @PostMapping("/attempt/{attemptId}/answer/{answerId}")
    public String gradeDescriptive(@PathVariable Long attemptId,
                                   @PathVariable Long answerId,
                                   @RequestParam BigDecimal awardedMarks,
                                   @RequestParam(required = false) String remarks,
                                   Authentication authentication,
                                   RedirectAttributes redirectAttributes) {
        evaluationService.evaluateDescriptiveAnswer(
                authentication.getName(), attemptId, answerId, awardedMarks, remarks);
        redirectAttributes.addFlashAttribute("successMessage", "Descriptive answer evaluation saved.");
        return "redirect:/faculty/evaluations/attempt/" + attemptId;
    }

    @PostMapping("/exam/{examId}/publish-results")
    public String publishResults(@PathVariable Long examId,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes) {
        evaluationService.publishExamResults(authentication.getName(), examId);
        redirectAttributes.addFlashAttribute("successMessage",
                "Examination results published directly to students.");
        return "redirect:/faculty/evaluations/exam/" + examId;
    }
}
