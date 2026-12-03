package com.examsphere.modules.questionbank.controller;

import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.questionbank.service.QuestionBankService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/faculty/questions")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyQuestionBankController {

    private final QuestionBankService questionBankService;
    private final FacultyAssignmentService assignmentService;

    public FacultyQuestionBankController(QuestionBankService questionBankService,
                                         FacultyAssignmentService assignmentService) {
        this.questionBankService = questionBankService;
        this.assignmentService = assignmentService;
    }

    @GetMapping
    public String listQuestions(@RequestParam(required = false) Long subjectId,
                                @RequestParam(required = false) QuestionType type,
                                @RequestParam(required = false) DifficultyLevel difficulty,
                                @RequestParam(required = false) String q,
                                Authentication authentication,
                                Model model) {
        String username = authentication.getName();
        model.addAttribute("assignedSubjects", assignmentService.getAssignedSubjectsForFaculty(username));
        model.addAttribute("questions", questionBankService.searchFacultyQuestions(username, subjectId, type, difficulty, q));
        model.addAttribute("selectedSubjectId", subjectId);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedDifficulty", difficulty);
        model.addAttribute("keyword", q == null ? "" : q);
        model.addAttribute("types", QuestionType.values());
        model.addAttribute("difficulties", DifficultyLevel.values());
        return "faculty/questions";
    }

    @PostMapping("/mcq")
    public String createMcq(@RequestParam Long subjectId,
                            @RequestParam DifficultyLevel difficulty,
                            @RequestParam String topic,
                            @RequestParam String promptText,
                            @RequestParam BigDecimal maxMarks,
                            @RequestParam(defaultValue = "false") boolean allowMultiple,
                            @RequestParam(defaultValue = "0") BigDecimal negativeMarks,
                            @RequestParam(defaultValue = "false") boolean partialMarking,
                            @RequestParam("optionText") List<String> optionTexts,
                            @RequestParam(value = "correctIndices", required = false) List<Integer> correctIndices,
                            @RequestParam(value = "attachment", required = false) MultipartFile attachment,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        List<McqQuestion.OptionDraft> drafts = buildOptionDrafts(optionTexts, correctIndices);
        questionBankService.createMcqQuestion(
                authentication.getName(), subjectId, difficulty, topic, promptText,
                maxMarks, allowMultiple, negativeMarks, partialMarking, drafts, attachment
        );
        redirectAttributes.addFlashAttribute("successMessage", "MCQ question added to Question Bank.");
        return "redirect:/faculty/questions?subjectId=" + subjectId;
    }

    @PostMapping("/descriptive")
    public String createDescriptive(@RequestParam Long subjectId,
                                    @RequestParam DifficultyLevel difficulty,
                                    @RequestParam String topic,
                                    @RequestParam String promptText,
                                    @RequestParam BigDecimal maxMarks,
                                    @RequestParam String evaluationRubric,
                                    @RequestParam(required = false) Integer maxWordCount,
                                    @RequestParam(value = "attachment", required = false) MultipartFile attachment,
                                    Authentication authentication,
                                    RedirectAttributes redirectAttributes) {
        questionBankService.createDescriptiveQuestion(
                authentication.getName(), subjectId, difficulty, topic, promptText,
                maxMarks, evaluationRubric, maxWordCount, attachment
        );
        redirectAttributes.addFlashAttribute("successMessage", "Descriptive question added to Question Bank.");
        return "redirect:/faculty/questions?subjectId=" + subjectId;
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id,
                         Authentication authentication,
                         RedirectAttributes redirectAttributes) {
        questionBankService.toggleQuestionStatus(authentication.getName(), id);
        redirectAttributes.addFlashAttribute("successMessage", "Question status updated.");
        return "redirect:/faculty/questions";
    }

    @PostMapping("/import-csv")
    public String importCsv(@RequestParam Long subjectId,
                            @RequestParam("file") MultipartFile file,
                            Authentication authentication,
                            RedirectAttributes redirectAttributes) {
        QuestionBankService.QuestionImportReport report = questionBankService.importFromCsv(
                authentication.getName(), subjectId, file);
        redirectAttributes.addFlashAttribute("successMessage",
                "CSV Import complete: " + report.importedCount() + " imported, " + report.skippedCount() + " skipped.");
        if (!report.errors().isEmpty()) {
            redirectAttributes.addFlashAttribute("warningMessage", String.join(" | ", report.errors()));
        }
        return "redirect:/faculty/questions?subjectId=" + subjectId;
    }

    private List<McqQuestion.OptionDraft> buildOptionDrafts(List<String> optionTexts, List<Integer> correctIndices) {
        List<McqQuestion.OptionDraft> drafts = new ArrayList<>();
        List<Integer> correct = correctIndices == null ? List.of() : correctIndices;
        for (int i = 0; i < optionTexts.size(); i++) {
            String text = optionTexts.get(i);
            if (text != null && !text.isBlank()) {
                drafts.add(new McqQuestion.OptionDraft(text.trim(), correct.contains(i)));
            }
        }
        return drafts;
    }
}
