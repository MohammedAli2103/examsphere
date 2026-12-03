package com.examsphere.modules.evaluation.service;

import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.evaluation.strategy.DescriptiveEvaluationStrategy;
import com.examsphere.modules.evaluation.strategy.EvaluationStrategy;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.repository.StudentAnswerRepository;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaperItem;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.result.entity.ExamResult;
import com.examsphere.modules.result.repository.ExamResultRepository;
import com.examsphere.security.OwnershipGuardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Coordinates polymorphic evaluation strategies and result calculation.
 * Demonstrates Method Overloading for single-answer vs full-attempt evaluation.
 */
@Service
public class EvaluationService {

    private final Map<QuestionType, EvaluationStrategy<?>> strategyMap;
    private final DescriptiveEvaluationStrategy descriptiveStrategy;
    private final StudentAnswerRepository answerRepository;
    private final ExamAttemptRepository attemptRepository;
    private final ExamResultRepository resultRepository;
    private final ExaminationRepository examinationRepository;
    private final OwnershipGuardService ownershipGuard;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public EvaluationService(List<EvaluationStrategy<?>> strategies,
                             DescriptiveEvaluationStrategy descriptiveStrategy,
                             StudentAnswerRepository answerRepository,
                             ExamAttemptRepository attemptRepository,
                             ExamResultRepository resultRepository,
                             ExaminationRepository examinationRepository,
                             OwnershipGuardService ownershipGuard,
                             NotificationService notificationService,
                             AuditService auditService) {
        this.strategyMap = new EnumMap<>(QuestionType.class);
        for (EvaluationStrategy<?> strategy : strategies) {
            for (QuestionType type : strategy.supportedTypes()) {
                this.strategyMap.put(type, strategy);
            }
        }
        this.descriptiveStrategy = descriptiveStrategy;
        this.answerRepository = answerRepository;
        this.attemptRepository = attemptRepository;
        this.resultRepository = resultRepository;
        this.examinationRepository = examinationRepository;
        this.ownershipGuard = ownershipGuard;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @SuppressWarnings("unchecked")
    public BigDecimal evaluate(StudentAnswer answer, BigDecimal allocatedMarks, boolean negativeMarkingEnabled) {
        Question question = answer.getQuestion();
        EvaluationStrategy<Question> strategy = (EvaluationStrategy<Question>) strategyMap.get(question.getQuestionType());
        if (strategy == null) {
            throw new IllegalStateException("No evaluation strategy registered for " + question.getQuestionType());
        }
        return strategy.evaluate(question, answer, allocatedMarks, negativeMarkingEnabled);
    }

    @Transactional
    public ExamResult evaluate(ExamAttempt attempt) {
        Examination exam = attempt.getExamination();
        Map<Long, QuestionPaperItem> itemsByQuestionId = exam.getQuestionPaper().getItems().stream()
                .collect(Collectors.toMap(i -> i.getQuestion().getId(), Function.identity()));

        List<StudentAnswer> answers = answerRepository.findByAttemptId(attempt.getId());
        Map<Long, StudentAnswer> answersByQuestionId = answers.stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));

        BigDecimal totalObtained = BigDecimal.ZERO;
        boolean hasPendingManual = false;

        for (QuestionPaperItem item : exam.getQuestionPaper().getItems()) {
            Question question = item.getQuestion();
            StudentAnswer answer = answersByQuestionId.get(question.getId());

            if (question.isAutoGradable()) {
                BigDecimal score = BigDecimal.ZERO;
                if (answer != null) {
                    score = evaluate(answer, item.getAllocatedMarks(), exam.isNegativeMarkingEnabled());
                    answer.applyEvaluation(score, "Auto-evaluated");
                }
                totalObtained = totalObtained.add(score);
            } else {
                if (answer == null || !answer.hasResponse()) {
                    if (answer != null) {
                        answer.applyEvaluation(BigDecimal.ZERO, "No descriptive response submitted");
                    }
                } else if (answer.isEvaluated() && answer.getAwardedMarks() != null) {
                    totalObtained = totalObtained.add(answer.getAwardedMarks());
                } else {
                    hasPendingManual = true;
                }
            }
        }

        ExamResult result = resultRepository.findByAttemptId(attempt.getId())
                .orElseGet(() -> new ExamResult(attempt));
        result.updateScores(totalObtained, exam.getTotalMarks(), exam.getPassingMarks(), hasPendingManual);
        return resultRepository.save(result);
    }

    @Transactional
    public void evaluateDescriptiveAnswer(String facultyUsername,
                                          Long attemptId,
                                          Long answerId,
                                          BigDecimal awardedMarks,
                                          String remarks) {
        ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, attempt.getExamination().getSubject().getId());

        StudentAnswer answer = answerRepository.findById(answerId)
                .orElseThrow(() -> new ResourceNotFoundException("StudentAnswer", answerId));
        if (!answer.getAttempt().getId().equals(attemptId)) {
            throw new ValidationException("Answer does not belong to attempt #" + attemptId);
        }

        BigDecimal maxMarks = attempt.getExamination().getQuestionPaper().getItems().stream()
                .filter(i -> i.getQuestion().getId().equals(answer.getQuestion().getId()))
                .map(QuestionPaperItem::getAllocatedMarks)
                .findFirst()
                .orElse(answer.getQuestion().getMaxMarks());

        descriptiveStrategy.validateAwardedMarks(awardedMarks, maxMarks);
        answer.applyEvaluation(awardedMarks, remarks);
        evaluate(attempt);
    }

    @Transactional
    public void publishExamResults(String facultyUsername, Long examId) {
        Examination exam = examinationRepository.findWithDetailsById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination", examId));
        ownershipGuard.requireFacultySubjectAccess(facultyUsername, exam.getSubject().getId());

        List<ExamAttempt> attempts = attemptRepository.findByExaminationIdOrderByStartedAtDesc(examId);
        Instant now = Instant.now();

        for (ExamAttempt attempt : attempts) {
            if (attempt.isInProgress()) {
                continue;
            }
            ExamResult result = evaluate(attempt);
            if (result.isPendingManualEvaluation()) {
                throw new ValidationException("Complete all descriptive evaluations before publishing results.");
            }
            result.publish(now);
            notificationService.notify(
                    attempt.getStudent().getUser(),
                    "Result Published: " + exam.getTitle(),
                    "Your score (" + result.getTotalObtainedMarks() + "/" + result.getTotalMaxMarks()
                            + ") is now available.",
                    NotificationType.RESULT_PUBLISHED,
                    "/student/results"
            );
        }

        exam.markResultsPublished();
        auditService.log(facultyUsername, "RESULTS_PUBLISHED", "Examination", String.valueOf(examId),
                "Published examination results for '" + exam.getTitle() + "'", null);
    }
}
