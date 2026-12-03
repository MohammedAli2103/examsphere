package com.examsphere.modules.exam.controller;

import com.examsphere.modules.academic.service.AcademicStructureService;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.examsecurity.repository.SecurityPolicyRepository;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.paperbuilder.service.QuestionPaperService;
import org.springframework.format.annotation.DateTimeFormat;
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
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/faculty/exams")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyExamController {

    private final ExaminationService examinationService;
    private final QuestionPaperService paperService;
    private final SecurityPolicyRepository policyRepository;
    private final AcademicStructureService academicService;
    private final FacultyAssignmentService assignmentService;

    public FacultyExamController(ExaminationService examinationService,
                                 QuestionPaperService paperService,
                                 SecurityPolicyRepository policyRepository,
                                 AcademicStructureService academicService,
                                 FacultyAssignmentService assignmentService) {
        this.examinationService = examinationService;
        this.paperService = paperService;
        this.policyRepository = policyRepository;
        this.academicService = academicService;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public String listExams(Authentication authentication, Model model) {
        String username = authentication.getName();
        List<QuestionPaper> finalizedPapers = paperService.listFacultyPapers(username).stream()
                .filter(QuestionPaper::isFinalized)
                .toList();

        model.addAttribute("exams", examinationService.listFacultyExams(username));
        model.addAttribute("finalizedPapers", finalizedPapers);
        model.addAttribute("policies", policyRepository.findAllByOrderByPolicyNameAsc());
        model.addAttribute("sections", academicService.listSections());
        model.addAttribute("eligibilityTypes", EligibilityType.values());
        return "faculty/exams";
    }

    @PostMapping
    public String createExam(@RequestParam String title,
                             @RequestParam Long paperId,
                             @RequestParam(required = false) Long securityPolicyId,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime windowStart,
                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime windowEnd,
                             @RequestParam int durationMinutes,
                             @RequestParam BigDecimal passingMarks,
                             @RequestParam(defaultValue = "false") boolean negativeMarkingEnabled,
                             @RequestParam(defaultValue = "false") boolean randomizeQuestions,
                             @RequestParam(required = false) String instructions,
                             @RequestParam EligibilityType eligibilityType,
                             @RequestParam(required = false) Long eligibleSectionId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        Examination exam = examinationService.createExamination(
                authentication.getName(), title, paperId, securityPolicyId,
                windowStart, windowEnd, durationMinutes, passingMarks,
                negativeMarkingEnabled, randomizeQuestions, instructions,
                eligibilityType, eligibleSectionId
        );
        redirectAttributes.addFlashAttribute("successMessage", "Draft examination created: " + exam.getTitle());
        return "redirect:/faculty/exams/" + exam.getId() + "/preview";
    }

    @GetMapping("/{examId}/preview")
    public String previewExam(@PathVariable Long examId, Authentication authentication, Model model) {
        Examination exam = examinationService.getOwnedExam(authentication.getName(), examId);
        model.addAttribute("exam", exam);
        return "faculty/exam-preview";
    }

    @PostMapping("/{examId}/publish")
    public String publishExam(@PathVariable Long examId,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        examinationService.publishExamination(authentication.getName(), examId);
        redirectAttributes.addFlashAttribute("successMessage",
                "Examination published directly to eligible students.");
        return "redirect:/faculty/exams";
    }
}
