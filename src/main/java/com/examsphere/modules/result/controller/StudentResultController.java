package com.examsphere.modules.result.controller;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.report.service.AnalyticsService;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Controller
@RequestMapping("/student/results")
@PreAuthorize("hasRole('STUDENT')")
public class StudentResultController {

    private final ExamResultRepository resultRepository;
    private final AnalyticsService analyticsService;

    public StudentResultController(ExamResultRepository resultRepository, AnalyticsService analyticsService) {
        this.resultRepository = resultRepository;
        this.analyticsService = analyticsService;
    }

    @GetMapping
    public String viewPublishedResults(Authentication authentication, Model model) {
        String username = authentication.getName();
        List<ExamResult> results = resultRepository
                .findByAttemptStudentUserUsernameIgnoreCaseAndPublishedTrueOrderByPublishedAtDesc(username);

        BigDecimal averagePercentage = results.isEmpty()
                ? BigDecimal.ZERO
                : results.stream()
                        .map(ExamResult::getPercentage)
                        .reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);

        long passedCount = results.stream().filter(ExamResult::isPassed).count();
        model.addAttribute("results", results);
        model.addAttribute("averagePercentage", averagePercentage);
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("performance", analyticsService.summarizeStudentResults(results));
        return "student/results";
    }

    @GetMapping("/{resultId}")
    public String viewScorecard(@PathVariable Long resultId, Authentication authentication, Model model) {
        ExamResult result = resultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamResult", resultId));
        if (!result.getAttempt().getStudent().getUser().getUsername().equalsIgnoreCase(authentication.getName())) {
            throw new UnauthorizedAccessException("You cannot view another student's result.");
        }
        if (!result.isPublished()) {
            throw new UnauthorizedAccessException("Results for this examination have not been published yet.");
        }
        model.addAttribute("result", result);
        return "student/result-detail";
    }
}
