package com.examsphere.modules.assignment.controller;

import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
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
@RequestMapping("/admin/assignments")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAssignmentController {

    private final FacultyAssignmentService assignmentService;
    private final FacultyProfileRepository facultyProfileRepository;
    private final AcademicStructureService academicService;

    public AdminAssignmentController(FacultyAssignmentService assignmentService,
                                     FacultyProfileRepository facultyProfileRepository,
                                     AcademicStructureService academicService) {
        this.assignmentService = assignmentService;
        this.facultyProfileRepository = facultyProfileRepository;
        this.academicService = academicService;
    }

    @GetMapping
    public String listAssignments(Model model) {
        model.addAttribute("assignments", assignmentService.listAllAssignments());
        model.addAttribute("facultyList", facultyProfileRepository.findAllByOrderByEmployeeCodeAsc());
        model.addAttribute("subjects", academicService.listSubjects());
        model.addAttribute("sections", academicService.listSections());
        return "admin/assignments";
    }

    @PostMapping
    public String assign(@RequestParam Long facultyId,
                         @RequestParam Long subjectId,
                         @RequestParam Long sectionId,
                         RedirectAttributes redirectAttributes) {
        assignmentService.assignFaculty(facultyId, subjectId, sectionId);
        redirectAttributes.addFlashAttribute("successMessage", "Faculty assigned successfully.");
        return "redirect:/admin/assignments";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        assignmentService.toggleAssignment(id);
        redirectAttributes.addFlashAttribute("successMessage", "Assignment status updated.");
        return "redirect:/admin/assignments";
    }
}
