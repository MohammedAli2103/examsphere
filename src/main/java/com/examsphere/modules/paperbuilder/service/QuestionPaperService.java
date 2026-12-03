package com.examsphere.modules.paperbuilder.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.paperbuilder.entity.QuestionPaperItem;
import com.examsphere.modules.paperbuilder.repository.QuestionPaperRepository;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.security.OwnershipGuardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class QuestionPaperService {

    private final QuestionPaperRepository paperRepository;
    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultyAssignmentService assignmentService;
    private final OwnershipGuardService ownershipGuard;
    private final AuditService auditService;

    public QuestionPaperService(QuestionPaperRepository paperRepository,
                                QuestionRepository questionRepository,
                                SubjectRepository subjectRepository,
                                FacultyProfileRepository facultyProfileRepository,
                                FacultyAssignmentService assignmentService,
                                OwnershipGuardService ownershipGuard,
                                AuditService auditService) {
        this.paperRepository = paperRepository;
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.assignmentService = assignmentService;
        this.ownershipGuard = ownershipGuard;
        this.auditService = auditService;
    }

    @Transactional
    public QuestionPaper createDraftPaper(String facultyUsername, Long subjectId, String title, String instructions) {
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, subjectId);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        FacultyProfile faculty = facultyProfileRepository.findByUserUsernameIgnoreCase(facultyUsername)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyUsername));

        QuestionPaper paper = paperRepository.save(new QuestionPaper(title, subject, faculty, instructions));
        auditService.log(facultyUsername, "PAPER_CREATED", "QuestionPaper", String.valueOf(paper.getId()),
                "Created question paper '" + paper.getTitle() + "'", null);
        return paper;
    }

    @Transactional
    public void addQuestionToPaper(String facultyUsername, Long paperId, Long questionId, BigDecimal allocatedMarks) {
        QuestionPaper paper = getOwnedPaper(facultyUsername, paperId);
        Question question = questionRepository.findWithSubjectById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", questionId));

        if (!question.isActive()) {
            throw new ValidationException("Inactive questions cannot be added to a paper.");
        }
        if (!question.getSubject().getId().equals(paper.getSubject().getId())) {
            throw new ValidationException("Question must belong to the same subject as the question paper.");
        }
        BigDecimal marks = (allocatedMarks == null || allocatedMarks.compareTo(BigDecimal.ZERO) <= 0)
                ? question.getMaxMarks() : allocatedMarks;
        paper.addQuestion(question, marks);
    }

    @Transactional
    public void removeItemFromPaper(String facultyUsername, Long paperId, Long itemId) {
        QuestionPaper paper = getOwnedPaper(facultyUsername, paperId);
        paper.removeItem(itemId);
    }

    @Transactional
    public void reorderItem(String facultyUsername, Long paperId, Long itemId, int direction) {
        QuestionPaper paper = getOwnedPaper(facultyUsername, paperId);
        paper.moveItem(itemId, direction);
    }

    @Transactional
    public void updateItemMarks(String facultyUsername, Long paperId, Long itemId, BigDecimal newMarks) {
        if (newMarks == null || newMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Allocated marks must be positive.");
        }
        QuestionPaper paper = getOwnedPaper(facultyUsername, paperId);
        QuestionPaperItem target = paper.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("QuestionPaperItem", itemId));
        target.setAllocatedMarks(newMarks);
        paper.recalculateTotalMarks();
    }

    @Transactional
    public void finalizePaper(String facultyUsername, Long paperId) {
        QuestionPaper paper = getOwnedPaper(facultyUsername, paperId);
        paper.finalizePaper();
        auditService.log(facultyUsername, "PAPER_FINALIZED", "QuestionPaper", String.valueOf(paperId),
                "Finalized paper '" + paper.getTitle() + "' (" + paper.getTotalMarks() + " marks)", null);
    }

    @Transactional(readOnly = true)
    public QuestionPaper getOwnedPaper(String facultyUsername, Long paperId) {
        QuestionPaper paper = paperRepository.findWithItemsById(paperId)
                .orElseThrow(() -> new ResourceNotFoundException("QuestionPaper", paperId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, paper.getSubject().getId());
        return paper;
    }

    @Transactional(readOnly = true)
    public List<QuestionPaper> listFacultyPapers(String facultyUsername) {
        List<Long> subjectIds = assignmentService.getAssignedSubjectsForFaculty(facultyUsername)
                .stream().map(Subject::getId).toList();
        if (subjectIds.isEmpty()) {
            return List.of();
        }
        return paperRepository.findBySubjectIdInOrderByCreatedAtDesc(subjectIds);
    }
}
