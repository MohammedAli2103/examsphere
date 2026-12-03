package com.examsphere.modules.enrollment.controller;

import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.enrollment.service.StudentEnrollmentService;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/enrollments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminEnrollmentController {

    private final StudentEnrollmentService enrollmentService;
    private final StudentProfileRepository studentProfileRepository;
    private final AcademicStructureService academicService;

    public AdminEnrollmentController(StudentEnrollmentService enrollmentService,
                                     StudentProfileRepository studentProfileRepository,
                                     AcademicStructureService academicService) {
        this.enrollmentService = enrollmentService;
        this.studentProfileRepository = studentProfileRepository;
        this.academicService = academicService;
    }

    @GetMapping
    public String listEnrollments(Model model) {
        model.addAttribute("enrollments", enrollmentService.listAllEnrollments());
        model.addAttribute("students", studentProfileRepository.findAllByOrderByRollNumberAsc());
        model.addAttribute("subjects", academicService.listSubjects());
        model.addAttribute("sections", academicService.listSections());
        return "admin/enrollments";
    }

    @PostMapping
    public String enrollStudent(@RequestParam Long studentId,
                                @RequestParam Long subjectId,
                                RedirectAttributes redirectAttributes) {
        enrollmentService.enrollStudent(studentId, subjectId);
        redirectAttributes.addFlashAttribute("successMessage", "Student enrolled successfully.");
        return "redirect:/admin/enrollments";
    }

    @PostMapping("/bulk-section")
    public String enrollSection(@RequestParam Long sectionId,
                                @RequestParam Long subjectId,
                                RedirectAttributes redirectAttributes) {
        int count = enrollmentService.enrollSectionInSubject(sectionId, subjectId);
        redirectAttributes.addFlashAttribute("successMessage", "Bulk enrolled " + count + " students.");
        return "redirect:/admin/enrollments";
    }

    @PostMapping("/{id}/toggle")
    public String toggleEnrollment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        enrollmentService.toggleEnrollmentStatus(id);
        redirectAttributes.addFlashAttribute("successMessage", "Enrollment status updated.");
        return "redirect:/admin/enrollments";
    }
}
