package com.examsphere.modules.assignment.controller;

import com.examsphere.modules.assignment.entity.FacultyAssignment;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller
@RequestMapping("/faculty/assignments")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyAcademicController {

    private final FacultyAssignmentService assignmentService;
    private final StudentEnrollmentService enrollmentService;

    public FacultyAcademicController(FacultyAssignmentService assignmentService,
                                     StudentEnrollmentService enrollmentService) {
        this.assignmentService = assignmentService;
        this.enrollmentService = enrollmentService;
    }

    @GetMapping
    public String viewAssignedSubjectsAndStudents(Authentication authentication, Model model) {
        List<FacultyAssignment> assignments = assignmentService.listAssignmentsForFaculty(authentication.getName());
        List<Long> subjectIds = assignments.stream()
                .map(a -> a.getSubject().getId())
                .distinct()
                .toList();

        model.addAttribute("assignments", assignments);
        model.addAttribute("enrolledStudents", enrollmentService.listActiveEnrollmentsForSubjects(subjectIds));
        return "faculty/assignments";
    }
}
