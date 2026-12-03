package com.examsphere.modules.paperbuilder.controller;

import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.paperbuilder.service.QuestionPaperService;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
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

@Controller
@RequestMapping("/faculty/papers")
@PreAuthorize("hasRole('FACULTY')")
public class FacultyPaperController {

    private final QuestionPaperService paperService;
    private final FacultyAssignmentService assignmentService;
    private final QuestionRepository questionRepository;

    public FacultyPaperController(QuestionPaperService paperService,
                                  FacultyAssignmentService assignmentService,
                                  QuestionRepository questionRepository) {
        this.paperService = paperService;
        this.assignmentService = assignmentService;
        this.questionRepository = questionRepository;
    }

    @GetMapping
    public String listPapers(Authentication authentication, Model model) {
        String username = authentication.getName();
        model.addAttribute("papers", paperService.listFacultyPapers(username));
        model.addAttribute("assignedSubjects", assignmentService.getAssignedSubjectsForFaculty(username));
        return "faculty/papers";
    }

    @PostMapping
    public String createPaper(@RequestParam Long subjectId,
                              @RequestParam String title,
                              @RequestParam(required = false) String instructions,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        QuestionPaper paper = paperService.createDraftPaper(authentication.getName(), subjectId, title, instructions);
        redirectAttributes.addFlashAttribute("successMessage", "Draft question paper created.");
        return "redirect:/faculty/papers/" + paper.getId();
    }

    @GetMapping("/{paperId}")
    public String editPaper(@PathVariable Long paperId, Authentication authentication, Model model) {
        QuestionPaper paper = paperService.getOwnedPaper(authentication.getName(), paperId);
        model.addAttribute("paper", paper);
        model.addAttribute("availableQuestions",
                questionRepository.findBySubjectIdAndActiveTrueOrderByTopicAsc(paper.getSubject().getId()));
        return "faculty/paper-builder";
    }

    @PostMapping("/{paperId}/add-question")
    public String addQuestion(@PathVariable Long paperId,
                              @RequestParam Long questionId,
                              @RequestParam(required = false) BigDecimal allocatedMarks,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        paperService.addQuestionToPaper(authentication.getName(), paperId, questionId, allocatedMarks);
        redirectAttributes.addFlashAttribute("successMessage", "Question added to paper.");
        return "redirect:/faculty/papers/" + paperId;
    }

    @PostMapping("/{paperId}/items/{itemId}/remove")
    public String removeItem(@PathVariable Long paperId,
                             @PathVariable Long itemId,
                             Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        paperService.removeItemFromPaper(authentication.getName(), paperId, itemId);
        redirectAttributes.addFlashAttribute("successMessage", "Question removed from paper.");
        return "redirect:/faculty/papers/" + paperId;
    }

    @PostMapping("/{paperId}/items/{itemId}/move")
    public String moveItem(@PathVariable Long paperId,
                           @PathVariable Long itemId,
                           @RequestParam int direction,
                           Authentication authentication) {
        paperService.reorderItem(authentication.getName(), paperId, itemId, direction);
        return "redirect:/faculty/papers/" + paperId;
    }

    @PostMapping("/{paperId}/items/{itemId}/marks")
    public String updateMarks(@PathVariable Long paperId,
                              @PathVariable Long itemId,
                              @RequestParam BigDecimal allocatedMarks,
                              Authentication authentication,
                              RedirectAttributes redirectAttributes) {
        paperService.updateItemMarks(authentication.getName(), paperId, itemId, allocatedMarks);
        redirectAttributes.addFlashAttribute("successMessage", "Item marks updated.");
        return "redirect:/faculty/papers/" + paperId;
    }

    @PostMapping("/{paperId}/finalize")
    public String finalizePaper(@PathVariable Long paperId,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        paperService.finalizePaper(authentication.getName(), paperId);
        redirectAttributes.addFlashAttribute("successMessage", "Question paper finalized and ready for exam scheduling.");
        return "redirect:/faculty/papers/" + paperId;
    }
}
