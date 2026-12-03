package com.examsphere.modules.enrollment.controller;

import com.examsphere.modules.academic.entity.Section;
import com.examsphere.modules.academic.repository.SectionRepository;
import com.examsphere.modules.assignment.entity.FacultyAssignment;
import com.examsphere.modules.assignment.repository.FacultyAssignmentRepository;
import com.examsphere.modules.enrollment.entity.StudentEnrollment;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student/subjects")
@PreAuthorize("hasRole('STUDENT')")
public class StudentAcademicController {

    private final StudentEnrollmentService enrollmentService;
    private final StudentProfileRepository studentProfileRepository;
    private final SectionRepository sectionRepository;
    private final FacultyAssignmentRepository facultyAssignmentRepository;

    public StudentAcademicController(StudentEnrollmentService enrollmentService,
                                     StudentProfileRepository studentProfileRepository,
                                     SectionRepository sectionRepository,
                                     FacultyAssignmentRepository facultyAssignmentRepository) {
        this.enrollmentService = enrollmentService;
        this.studentProfileRepository = studentProfileRepository;
        this.sectionRepository = sectionRepository;
        this.facultyAssignmentRepository = facultyAssignmentRepository;
    }

    @GetMapping
    public String viewEnrolledSubjects(Authentication authentication, Model model) {
        String username = authentication.getName();
        List<StudentEnrollment> enrollments = enrollmentService.listActiveEnrollmentsForStudent(username);
        StudentProfile profile = studentProfileRepository.findByUserUsernameIgnoreCase(username).orElse(null);
        Section section = (profile != null && profile.getSectionId() != null)
                ? sectionRepository.findById(profile.getSectionId()).orElse(null)
                : null;

        List<Long> subjectIds = enrollments.stream().map(e -> e.getSubject().getId()).toList();
        Map<Long, List<FacultyAssignment>> facultyBySubject = subjectIds.isEmpty()
                ? Map.of()
                : facultyAssignmentRepository.findBySubjectIdInAndActiveTrue(subjectIds).stream()
                        .collect(Collectors.groupingBy(a -> a.getSubject().getId()));

        model.addAttribute("enrollments", enrollments);
        model.addAttribute("studentProfile", profile);
        model.addAttribute("section", section);
        model.addAttribute("facultyBySubject", facultyBySubject);
        return "student/subjects";
    }
}
