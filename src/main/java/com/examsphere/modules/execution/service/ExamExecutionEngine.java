package com.examsphere.modules.execution.service;

import com.examsphere.common.exception.AttemptExpiredException;
import com.examsphere.common.exception.ExamStateException;
import com.examsphere.common.exception.ResourceNotFoundException;
import com.examsphere.common.exception.UnauthorizedAccessException;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.evaluation.service.EvaluationService;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.examsecurity.service.ExamSecurityEngine;
import com.examsphere.modules.examsecurity.service.PolicyAutoSubmitEvent;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.repository.StudentAnswerRepository;
import com.examsphere.modules.notification.enums.NotificationType;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaperItem;
import com.examsphere.modules.questionbank.entity.McqQuestion;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.questionbank.repository.McqQuestionRepository;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExamExecutionEngine {

    public record OptionView(Long id, String optionText) {
    }

    public record RunnerQuestionView(
            Long questionId,
            int order,
            String questionType,
            String promptText,
            String topic,
            String allocatedMarks,
            boolean allowMultiple,
            Integer maxWordCount,
            List<OptionView> options,
            Set<Long> savedOptionIds,
            String savedDescriptiveText,
            boolean markedForReview
    ) {
    }

    public record AttemptRunnerState(
            ExamAttempt attempt,
            long remainingSeconds,
            List<RunnerQuestionView> questions
    ) {
    }

    private final ExamAttemptRepository attemptRepository;
    private final StudentAnswerRepository answerRepository;
    private final ExaminationRepository examinationRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final QuestionRepository questionRepository;
    private final McqQuestionRepository mcqQuestionRepository;
    private final ExaminationService examinationService;
    private final AttemptLockManager lockManager;
    private final ExamSecurityEngine securityEngine;
    private final EvaluationService evaluationService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public ExamExecutionEngine(ExamAttemptRepository attemptRepository,
                               StudentAnswerRepository answerRepository,
                               ExaminationRepository examinationRepository,
                               StudentProfileRepository studentProfileRepository,
                               QuestionRepository questionRepository,
                               McqQuestionRepository mcqQuestionRepository,
                               ExaminationService examinationService,
                               AttemptLockManager lockManager,
                               ExamSecurityEngine securityEngine,
                               EvaluationService evaluationService,
                               NotificationService notificationService,
                               AuditService auditService) {
        this.attemptRepository = attemptRepository;
        this.answerRepository = answerRepository;
        this.examinationRepository = examinationRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.questionRepository = questionRepository;
        this.mcqQuestionRepository = mcqQuestionRepository;
        this.examinationService = examinationService;
        this.lockManager = lockManager;
        this.securityEngine = securityEngine;
        this.evaluationService = evaluationService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional
    public ExamAttempt startOrResumeAttempt(Long examId,
                                            String studentUsername,
                                            String ipAddress,
                                            String sessionId) {
        Examination exam = examinationRepository.findWithDetailsById(examId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination", examId));
        examinationService.verifyStudentEligibility(studentUsername, exam);

        Optional<ExamAttempt> existing = attemptRepository
                .findByExaminationIdAndStudentUserUsernameIgnoreCase(examId, studentUsername);

        Instant now = Instant.now();
        if (existing.isPresent()) {
            ExamAttempt attempt = existing.get();
            if (!attempt.isInProgress()) {
                throw new ExamStateException("You have already completed this examination (" + attempt.getStatus() + ").");
            }
            if (attempt.isExpiredAt(now)) {
                finalizeAttemptLocked(attempt.getId(), AttemptStatus.AUTO_SUBMITTED, now);
                throw new AttemptExpiredException("Examination duration has expired and your attempt was submitted.");
            }
            attempt.updateHeartbeat(ipAddress, sessionId, now);
            return attempt;
        }

        if (!exam.isWindowOpenAt(now)) {
            throw new ExamStateException("Examination window is not currently open.");
        }

        StudentProfile student = studentProfileRepository.findByUserUsernameIgnoreCase(studentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("StudentProfile", studentUsername));

        Instant durationEnd = now.plus(exam.getDurationMinutes(), ChronoUnit.MINUTES);
        Instant expiresAt = durationEnd.isBefore(exam.getWindowEnd()) ? durationEnd : exam.getWindowEnd();

        List<Long> orderedQuestionIds = exam.getQuestionPaper().getItems().stream()
                .map(i -> i.getQuestion().getId())
                .collect(Collectors.toCollection(ArrayList::new));
        if (exam.isRandomizeQuestions()) {
            Collections.shuffle(orderedQuestionIds);
        }
        String orderCsv = orderedQuestionIds.stream().map(String::valueOf).collect(Collectors.joining(","));

        ExamAttempt attempt = attemptRepository.save(
                new ExamAttempt(exam, student, now, expiresAt, ipAddress, sessionId, orderCsv)
        );
        auditService.log(studentUsername, "EXAM_ATTEMPT_STARTED", "ExamAttempt", String.valueOf(attempt.getId()),
                "Started examination '" + exam.getTitle() + "'", ipAddress);
        return attempt;
    }

    @Transactional(readOnly = true)
    public AttemptRunnerState loadAttemptRunnerState(Long attemptId, String studentUsername) {
        ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
        if (!attempt.getStudent().getUser().getUsername().equalsIgnoreCase(studentUsername)) {
            throw new UnauthorizedAccessException("You cannot access another student's examination attempt.");
        }
        if (!attempt.isInProgress()) {
            throw new ExamStateException("This attempt has already been submitted.");
        }

        Instant now = Instant.now();
        long remainingSeconds = attempt.getRemainingSecondsAt(now);

        Examination exam = examinationRepository.findWithDetailsById(attempt.getExamination().getId())
                .orElseThrow(() -> new ResourceNotFoundException("Examination", attempt.getExamination().getId()));
        Map<Long, QuestionPaperItem> itemsByQId = exam.getQuestionPaper().getItems().stream()
                .collect(Collectors.toMap(i -> i.getQuestion().getId(), Function.identity()));

        Map<Long, StudentAnswer> savedAnswers = answerRepository.findByAttemptId(attemptId).stream()
                .collect(Collectors.toMap(a -> a.getQuestion().getId(), Function.identity()));

        List<Long> orderedIds = parseOrderCsv(attempt.getQuestionOrderCsv(), exam);
        List<RunnerQuestionView> views = new ArrayList<>();

        int displayIndex = 1;
        for (Long qId : orderedIds) {
            QuestionPaperItem item = itemsByQId.get(qId);
            if (item == null) {
                continue;
            }
            Question q = item.getQuestion();
            StudentAnswer ans = savedAnswers.get(qId);

            boolean allowMultiple = false;
            Integer maxWords = null;
            List<OptionView> optionViews = List.of();
            if (q.getQuestionType().isAutoGradable()) {
                McqQuestion mcq = mcqQuestionRepository.findWithOptionsById(q.getId()).orElse(null);
                if (mcq != null) {
                    allowMultiple = mcq.isAllowMultiple();
                    optionViews = mcq.getOptions().stream()
                            .map(opt -> new OptionView(opt.getId(), opt.getOptionText()))
                            .toList();
                }
            } else if (q instanceof com.examsphere.modules.questionbank.entity.DescriptiveQuestion desc) {
                maxWords = desc.getMaxWordCount();
            }

            views.add(new RunnerQuestionView(
                    q.getId(),
                    displayIndex++,
                    q.getQuestionType().name(),
                    q.getPromptText(),
                    q.getTopic(),
                    item.getAllocatedMarks().toPlainString(),
                    allowMultiple,
                    maxWords,
                    optionViews,
                    ans != null ? ans.getSelectedOptionIds() : Set.of(),
                    ans != null ? ans.getDescriptiveText() : "",
                    ans != null && ans.isMarkedForReview()
            ));
        }

        return new AttemptRunnerState(attempt, remainingSeconds, views);
    }

    @Transactional
    public Instant saveAnswer(Long attemptId,
                              String studentUsername,
                              Long questionId,
                              Set<Long> selectedOptionIds,
                              String descriptiveText,
                              boolean markedForReview,
                              String observedIp) {
        return lockManager.executeWithLock(attemptId, () -> {
            ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                    .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
            if (!attempt.getStudent().getUser().getUsername().equalsIgnoreCase(studentUsername)) {
                throw new UnauthorizedAccessException("Attempt ownership verification failed.");
            }
            Instant now = Instant.now();
            if (!attempt.isInProgress()) {
                throw new ExamStateException("Cannot save answers after submission.");
            }
            if (attempt.isExpiredAt(now)) {
                finalizeAttemptLocked(attemptId, AttemptStatus.AUTO_SUBMITTED, now);
                throw new AttemptExpiredException("Time has expired. Your attempt has been automatically submitted.");
            }

            Question question = questionRepository.findById(questionId)
                    .orElseThrow(() -> new ResourceNotFoundException("Question", questionId));

            StudentAnswer answer = answerRepository.findByAttemptIdAndQuestionId(attemptId, questionId)
                    .orElseGet(() -> new StudentAnswer(attempt, question));
            answer.updateResponse(selectedOptionIds, descriptiveText, markedForReview, now);
            answerRepository.save(answer);

            securityEngine.checkRapidAnswering(attempt, now, observedIp);
            return now;
        });
    }

    @Transactional
    public ExamAttempt submitAttempt(Long attemptId, String studentUsername) {
        return lockManager.executeWithLock(attemptId, () -> {
            ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                    .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
            if (!attempt.getStudent().getUser().getUsername().equalsIgnoreCase(studentUsername)) {
                throw new UnauthorizedAccessException("Attempt ownership verification failed.");
            }
            if (!attempt.isInProgress()) {
                return attempt;
            }
            Instant now = Instant.now();
            AttemptStatus targetStatus = attempt.isExpiredAt(now)
                    ? AttemptStatus.AUTO_SUBMITTED
                    : AttemptStatus.SUBMITTED;
            return finalizeAttemptLocked(attemptId, targetStatus, now);
        });
    }

    @Transactional
    public void autoSubmitExpiredAttempt(Long attemptId) {
        finalizeAttemptLocked(attemptId, AttemptStatus.AUTO_SUBMITTED, Instant.now());
    }

    @EventListener
    @Transactional
    public void onPolicyAutoSubmit(PolicyAutoSubmitEvent event) {
        finalizeAttemptLocked(event.attemptId(), AttemptStatus.TERMINATED_BY_POLICY, Instant.now());
    }

    private ExamAttempt finalizeAttemptLocked(Long attemptId, AttemptStatus status, Instant now) {
        return lockManager.executeWithLock(attemptId, () -> {
            ExamAttempt attempt = attemptRepository.findWithDetailsById(attemptId)
                    .orElseThrow(() -> new ResourceNotFoundException("ExamAttempt", attemptId));
            if (!attempt.isInProgress()) {
                return attempt;
            }
            attempt.markSubmitted(status, now);
            evaluationService.evaluate(attempt);

            notificationService.notify(
                    attempt.getStudent().getUser(),
                    "Examination Submitted: " + attempt.getExamination().getTitle(),
                    "Submission recorded with status: " + status.name() + ". Results will be visible once published.",
                    NotificationType.EXAM_COMPLETED,
                    "/student/exams"
            );
            auditService.log(attempt.getStudent().getUser().getUsername(),
                    "EXAM_SUBMITTED", "ExamAttempt", String.valueOf(attemptId),
                    "Attempt finalized with status " + status, attempt.getLastKnownIp());
            return attempt;
        });
    }

    private List<Long> parseOrderCsv(String csv, Examination exam) {
        if (csv == null || csv.isBlank()) {
            return exam.getQuestionPaper().getItems().stream()
                    .map(i -> i.getQuestion().getId())
                    .toList();
        }
        return Arrays.stream(csv.split(","))
                .filter(s -> !s.isBlank())
                .map(Long::parseLong)
                .toList();
    }
}
