package com.examsphere.modules.academic.controller;

import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/academic")
@PreAuthorize("hasRole('ADMIN')")
public class AdminAcademicController {

    private final AcademicStructureService academicService;
    private final StudentProfileRepository studentProfileRepository;
    private final FacultyProfileRepository facultyProfileRepository;

    public AdminAcademicController(AcademicStructureService academicService,
                                   StudentProfileRepository studentProfileRepository,
                                   FacultyProfileRepository facultyProfileRepository) {
        this.academicService = academicService;
        this.studentProfileRepository = studentProfileRepository;
        this.facultyProfileRepository = facultyProfileRepository;
    }

    @GetMapping
    public String academicHome(Model model) {
        model.addAttribute("departments", academicService.listDepartments());
        model.addAttribute("courses", academicService.listCourses());
        model.addAttribute("semesters", academicService.listSemesters());
        model.addAttribute("sections", academicService.listSections());
        model.addAttribute("subjects", academicService.listSubjects());
        model.addAttribute("students", studentProfileRepository.findAllByOrderByRollNumberAsc());
        model.addAttribute("facultyList", facultyProfileRepository.findAllByOrderByEmployeeCodeAsc());
        return "admin/academic";
    }

    @PostMapping("/departments")
    public String createDepartment(@RequestParam String code,
                                   @RequestParam String name,
                                   @RequestParam(required = false) String description,
                                   RedirectAttributes redirectAttributes) {
        academicService.createDepartment(code, name, description);
        redirectAttributes.addFlashAttribute("successMessage", "Department created.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/courses")
    public String createCourse(@RequestParam String code,
                               @RequestParam String name,
                               @RequestParam int durationSemesters,
                               @RequestParam Long departmentId,
                               RedirectAttributes redirectAttributes) {
        academicService.createCourse(code, name, durationSemesters, departmentId);
        redirectAttributes.addFlashAttribute("successMessage", "Course created.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/semesters")
    public String createSemester(@RequestParam Long courseId,
                                 @RequestParam int semesterNumber,
                                 @RequestParam String academicYear,
                                 RedirectAttributes redirectAttributes) {
        academicService.createSemester(courseId, semesterNumber, academicYear);
        redirectAttributes.addFlashAttribute("successMessage", "Semester created.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/sections")
    public String createSection(@RequestParam Long semesterId,
                                @RequestParam String name,
                                RedirectAttributes redirectAttributes) {
        academicService.createSection(semesterId, name);
        redirectAttributes.addFlashAttribute("successMessage", "Section created.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/subjects")
    public String createSubject(@RequestParam String code,
                                @RequestParam String name,
                                @RequestParam int credits,
                                @RequestParam Long semesterId,
                                @RequestParam(required = false) String description,
                                RedirectAttributes redirectAttributes) {
        academicService.createSubject(code, name, credits, semesterId, description);
        redirectAttributes.addFlashAttribute("successMessage", "Subject created.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/students/placement")
    public String assignStudentSection(@RequestParam Long studentProfileId,
                                       @RequestParam Long sectionId,
                                       RedirectAttributes redirectAttributes) {
        academicService.updateStudentAcademicPlacement(studentProfileId, sectionId);
        redirectAttributes.addFlashAttribute("successMessage", "Student academic placement updated.");
        return "redirect:/admin/academic";
    }

    @PostMapping("/faculty/department")
    public String assignFacultyDepartment(@RequestParam Long facultyProfileId,
                                          @RequestParam Long departmentId,
                                          @RequestParam(required = false) String designation,
                                          RedirectAttributes redirectAttributes) {
        academicService.updateFacultyDepartment(facultyProfileId, departmentId, designation);
        redirectAttributes.addFlashAttribute("successMessage", "Faculty department updated.");
        return "redirect:/admin/academic";
    }
}
