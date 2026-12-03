package com.examsphere.modules.user.controller;

import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/student")
@PreAuthorize("hasRole('STUDENT')")
public class StudentDashboardController {

    private final UserService userService;
    private final StudentEnrollmentService enrollmentService;
    private final ExaminationService examinationService;
    private final ExamAttemptRepository attemptRepository;
    private final ExamResultRepository resultRepository;

    public StudentDashboardController(UserService userService,
                                      StudentEnrollmentService enrollmentService,
                                      ExaminationService examinationService,
                                      ExamAttemptRepository attemptRepository,
                                      ExamResultRepository resultRepository) {
        this.userService = userService;
        this.enrollmentService = enrollmentService;
        this.examinationService = examinationService;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        String username = authentication.getName();
        User studentUser = userService.getByUsername(username);
        var attempts = attemptRepository.findByStudentUserUsernameIgnoreCaseOrderByStartedAtDesc(username);

        model.addAttribute("studentUser", studentUser);
        model.addAttribute("rollNumber", userService.resolveInstitutionalCode(studentUser));
        model.addAttribute("enrolledSubjectsCount", enrollmentService.listActiveEnrollmentsForStudent(username).size());
        model.addAttribute("availableExamsCount", examinationService.listEligibleExamsForStudent(username).size());
        model.addAttribute("completedAttemptsCount", attempts.stream().filter(a -> !a.isInProgress()).count());
        model.addAttribute("publishedResultsCount",
                resultRepository.findByAttemptStudentUserUsernameIgnoreCaseAndPublishedTrueOrderByPublishedAtDesc(username).size());
        return "student/dashboard";
    }
}
