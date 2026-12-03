package com.examsphere.modules.user.controller;

import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/faculty")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyDashboardController {

    private final UserService userService;
    private final FacultyAssignmentService assignmentService;
    private final QuestionRepository questionRepository;
    private final ExaminationService examinationService;

    public FacultyDashboardController(UserService userService,
                                      FacultyAssignmentService assignmentService,
                                      QuestionRepository questionRepository,
                                      ExaminationService examinationService) {
        this.userService = userService;
        this.assignmentService = assignmentService;
        this.questionRepository = questionRepository;
        this.examinationService = examinationService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        String username = authentication.getName();
        User facultyUser = userService.getByUsername(username);
        var exams = examinationService.listFacultyExams(username);

        model.addAttribute("facultyUser", facultyUser);
        model.addAttribute("employeeCode", userService.resolveInstitutionalCode(facultyUser));
        model.addAttribute("assignedSubjectsCount", assignmentService.getAssignedSubjectsForFaculty(username).size());
        model.addAttribute("authoredQuestionsCount", questionRepository.countByAuthorUserUsernameIgnoreCase(username));
        model.addAttribute("examsCount", exams.size());
        model.addAttribute("pendingEvaluationsCount", exams.stream()
                .filter(e -> e.getStatus().name().equals("PUBLISHED") || e.getStatus().name().equals("COMPLETED"))
                .count());
        return "faculty/dashboard";
    }
}
