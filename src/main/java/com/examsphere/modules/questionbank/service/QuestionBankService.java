package com.examsphere.modules.questionbank.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.common.service.FileStorageService;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.academic.repository.SubjectRepository;
import com.examsphere.modules.assignment.service.FacultyAssignmentService;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.repository.FacultyProfileRepository;
import com.examsphere.security.OwnershipGuardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class QuestionBankService {

    public record QuestionImportReport(int importedCount, int skippedCount, List<String> errors) {
    }

    private final QuestionRepository questionRepository;
    private final SubjectRepository subjectRepository;
    private final FacultyProfileRepository facultyProfileRepository;
    private final FacultyAssignmentService assignmentService;
    private final OwnershipGuardService ownershipGuard;
    private final FileStorageService fileStorageService;
    private final AuditService auditService;

    public QuestionBankService(QuestionRepository questionRepository,
                               SubjectRepository subjectRepository,
                               FacultyProfileRepository facultyProfileRepository,
                               FacultyAssignmentService assignmentService,
                               OwnershipGuardService ownershipGuard,
                               FileStorageService fileStorageService,
                               AuditService auditService) {
        this.questionRepository = questionRepository;
        this.subjectRepository = subjectRepository;
        this.facultyProfileRepository = facultyProfileRepository;
        this.assignmentService = assignmentService;
        this.ownershipGuard = ownershipGuard;
        this.fileStorageService = fileStorageService;
        this.auditService = auditService;
    }

    @Transactional
    public McqQuestion createMcqQuestion(String facultyUsername,
                                         Long subjectId,
                                         DifficultyLevel difficulty,
                                         String topic,
                                         String promptText,
                                         BigDecimal maxMarks,
                                         boolean allowMultiple,
                                         BigDecimal negativeMarks,
                                         boolean partialMarking,
                                         List<McqQuestion.OptionDraft> options,
                                         MultipartFile attachment) {
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, subjectId);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        FacultyProfile faculty = facultyProfileRepository.findByUserUsernameIgnoreCase(facultyUsername)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyUsername));

        McqQuestion mcq = new McqQuestion(
                subject, faculty, difficulty, topic, promptText, maxMarks,
                allowMultiple, negativeMarks, partialMarking
        );
        mcq.replaceOptions(options);
        mcq.validateStructure();

        if (attachment != null && !attachment.isEmpty()) {
            mcq.setAttachmentPath(fileStorageService.store(attachment, "questions"));
        }

        McqQuestion saved = questionRepository.save(mcq);
        auditService.log(facultyUsername, "MCQ_CREATED", "Question", String.valueOf(saved.getId()),
                "Created MCQ for " + subject.getCode(), null);
        return saved;
    }

    @Transactional
    public DescriptiveQuestion createDescriptiveQuestion(String facultyUsername,
                                                         Long subjectId,
                                                         DifficultyLevel difficulty,
                                                         String topic,
                                                         String promptText,
                                                         BigDecimal maxMarks,
                                                         String evaluationRubric,
                                                         Integer maxWordCount,
                                                         MultipartFile attachment) {
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, subjectId);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", subjectId));
        FacultyProfile faculty = facultyProfileRepository.findByUserUsernameIgnoreCase(facultyUsername)
                .orElseThrow(() -> new ResourceNotFoundException("FacultyProfile", facultyUsername));

        DescriptiveQuestion descriptive = new DescriptiveQuestion(
                subject, faculty, difficulty, topic, promptText, maxMarks, evaluationRubric, maxWordCount
        );
        descriptive.validateStructure();

        if (attachment != null && !attachment.isEmpty()) {
            descriptive.setAttachmentPath(fileStorageService.store(attachment, "questions"));
        }

        DescriptiveQuestion saved = questionRepository.save(descriptive);
        auditService.log(facultyUsername, "DESCRIPTIVE_CREATED", "Question", String.valueOf(saved.getId()),
                "Created Descriptive question for " + subject.getCode(), null);
        return saved;
    }

    @Transactional
    public Question updateQuestion(String facultyUsername,
                                   Long questionId,
                                   DifficultyLevel difficulty,
                                   String topic,
                                   String promptText,
                                   BigDecimal maxMarks,
                                   boolean allowMultiple,
                                   BigDecimal negativeMarks,
                                   boolean partialMarking,
                                   List<McqQuestion.OptionDraft> options,
                                   String evaluationRubric,
                                   Integer maxWordCount) {
        Question question = questionRepository.findWithSubjectById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", questionId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, question.getSubject().getId());

        question.updateCommonFields(difficulty, topic, promptText, maxMarks);
        if (question instanceof McqQuestion mcq) {
            mcq.updateMcqSettings(allowMultiple, negativeMarks, partialMarking);
            if (options != null && !options.isEmpty()) {
                mcq.replaceOptions(options);
            }
        } else if (question instanceof DescriptiveQuestion desc) {
            desc.updateDescriptiveSettings(evaluationRubric, maxWordCount);
        }
        question.validateStructure();
        return question;
    }

    @Transactional
    public void toggleQuestionStatus(String facultyUsername, Long questionId) {
        Question question = questionRepository.findWithSubjectById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", questionId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, question.getSubject().getId());
        question.toggleActive();
    }

    @Transactional(readOnly = true)
    public Question getOwnedQuestion(String facultyUsername, Long questionId) {
        Question question = questionRepository.findWithSubjectById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Question", questionId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, question.getSubject().getId());
        return question;
    }

    @Transactional(readOnly = true)
    public List<Question> searchFacultyQuestions(String facultyUsername,
                                                 Long subjectId,
                                                 QuestionType type,
                                                 DifficultyLevel difficulty,
                                                 String keyword) {
        List<Question> base;
        if (subjectId != null) {
            ownershipGuard.requireFacultySubjectAccess(facultyUsername, subjectId);
            base = questionRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId);
        } else {
            List<Long> subjectIds = assignmentService.getAssignedSubjectsForFaculty(facultyUsername)
                    .stream().map(Subject::getId).toList();
            if (subjectIds.isEmpty()) {
                return List.of();
            }
            base = questionRepository.findBySubjectIdInOrderByCreatedAtDesc(subjectIds);
        }

        String lowerKeyword = keyword == null ? "" : keyword.trim().toLowerCase();
        return base.stream()
                .filter(q -> type == null || q.getQuestionType() == type)
                .filter(q -> difficulty == null || q.getDifficultyLevel() == difficulty)
                .filter(q -> lowerKeyword.isEmpty()
                        || q.getPromptText().toLowerCase().contains(lowerKeyword)
                        || q.getTopic().toLowerCase().contains(lowerKeyword))
                .toList();
    }

    /**
     * CSV format:
     * type(MCQ_SINGLE|MCQ_MULTIPLE|DESCRIPTIVE),difficulty,topic,promptText,maxMarks,negativeMarks,optionsOrRubric,correctOptionIndices(1-based semicolon separated)
     */
    @Transactional
    public QuestionImportReport importFromCsv(String facultyUsername, Long subjectId, MultipartFile file) {
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, subjectId);
        if (file == null || file.isEmpty()) {
            throw new ValidationException("CSV file must not be empty.");
        }

        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int row = 0;
            while ((line = reader.readLine()) != null) {
                row++;
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (row == 1 && trimmed.toLowerCase().startsWith("type,")) {
                    continue;
                }
                String[] cols = trimmed.split(",", -1);
                if (cols.length < 7) {
                    skipped++;
                    errors.add("Row " + row + ": expected at least 7 columns.");
                    continue;
                }
                try {
                    QuestionType type = QuestionType.valueOf(cols[0].trim().toUpperCase());
                    DifficultyLevel difficulty = DifficultyLevel.valueOf(cols[1].trim().toUpperCase());
                    String topic = cols[2].trim();
                    String prompt = cols[3].trim();
                    BigDecimal maxMarks = new BigDecimal(cols[4].trim());
                    BigDecimal negMarks = cols[5].trim().isEmpty() ? BigDecimal.ZERO : new BigDecimal(cols[5].trim());

                    if (type == QuestionType.DESCRIPTIVE) {
                        String rubric = cols[6].trim();
                        Integer wordLimit = cols.length > 7 && !cols[7].trim().isBlank()
                                ? Integer.parseInt(cols[7].trim()) : null;
                        createDescriptiveQuestion(facultyUsername, subjectId, difficulty, topic, prompt,
                                maxMarks, rubric, wordLimit, null);
                    } else {
                        String[] optTexts = cols[6].split("\\|");
                        String correctSpec = cols.length > 7 ? cols[7].trim() : "1";
                        List<Integer> correctIndices = new ArrayList<>();
                        for (String idx : correctSpec.split(";")) {
                            if (!idx.isBlank()) {
                                correctIndices.add(Integer.parseInt(idx.trim()));
                            }
                        }
                        List<McqQuestion.OptionDraft> drafts = new ArrayList<>();
                        for (int i = 0; i < optTexts.length; i++) {
                            drafts.add(new McqQuestion.OptionDraft(optTexts[i].trim(), correctIndices.contains(i + 1)));
                        }
                        createMcqQuestion(facultyUsername, subjectId, difficulty, topic, prompt, maxMarks,
                                type == QuestionType.MCQ_MULTIPLE, negMarks, false, drafts, null);
                    }
                    imported++;
                } catch (Exception ex) {
                    skipped++;
                    errors.add("Row " + row + ": " + ex.getMessage());
                }
            }
        } catch (IOException ex) {
            throw new ValidationException("Unable to read CSV file: " + ex.getMessage());
        }

        return new QuestionImportReport(imported, skipped, errors);
    }
}
