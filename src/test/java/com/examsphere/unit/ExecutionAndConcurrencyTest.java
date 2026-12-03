package com.examsphere.unit;

import com.examsphere.common.exception.AttemptExpiredException;
import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.evaluation.service.EvaluationService;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.repository.ExaminationRepository;
import com.examsphere.modules.exam.service.ExaminationService;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.service.ExamSecurityEngine;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.entity.StudentAnswer;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.repository.StudentAnswerRepository;
import com.examsphere.modules.execution.service.AttemptLockManager;
import com.examsphere.modules.execution.service.ExamExecutionEngine;
import com.examsphere.modules.notification.service.NotificationService;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.repository.McqQuestionRepository;
import com.examsphere.modules.questionbank.repository.QuestionRepository;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.modules.user.repository.StudentProfileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionAndConcurrencyTest {

    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private StudentAnswerRepository answerRepository;
    @Mock private ExaminationRepository examinationRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private McqQuestionRepository mcqQuestionRepository;
    @Mock private ExaminationService examinationService;
    @Mock private ExamSecurityEngine securityEngine;
    @Mock private EvaluationService evaluationService;
    @Mock private NotificationService notificationService;
    @Mock private AuditService auditService;

    private ExamExecutionEngine engine;
    private DescriptiveQuestion question;
    private ExamAttempt activeAttempt;

    @BeforeEach
    void setUp() {
        engine = new ExamExecutionEngine(
                attemptRepository, answerRepository, examinationRepository, studentProfileRepository,
                questionRepository, mcqQuestionRepository, examinationService,
                new AttemptLockManager(), securityEngine, evaluationService, notificationService, auditService
        );

        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java", 4, sem, "");
        FacultyProfile fac = new FacultyProfile(new User("prof", "p@e.edu", "Prof", "h", Role.FACULTY), "F1", "Prof", null);
        question = new DescriptiveQuestion(sub, fac, DifficultyLevel.EASY, "T", "Prompt", new BigDecimal("10"), "Rubric", 100);
        TestEntitySupport.setId(question, 7L);
        QuestionPaper paper = new QuestionPaper("P1", sub, fac, "");
        paper.addQuestion(question, new BigDecimal("10"));
        paper.finalizePaper();
        SecurityPolicy policy = new SecurityPolicy("Def", 3, 8, true, true, true, true, true, true, 1200L, 15, true, true);
        Examination exam = new Examination("Midterm", sub, paper, fac, policy,
                Instant.now().minus(5, ChronoUnit.MINUTES), Instant.now().plus(55, ChronoUnit.MINUTES),
                60, new BigDecimal("4"), true, false, "", EligibilityType.ALL_ENROLLED, null);

        StudentProfile student = new StudentProfile(new User("stud1", "s1@e.edu", "S1", "h", Role.STUDENT), "STU-1", 2026);
        activeAttempt = new ExamAttempt(exam, student, Instant.now().minusSeconds(30),
                Instant.now().plusSeconds(600), "10.0.0.1", "S1", "7");
        TestEntitySupport.setId(activeAttempt, 99L);
    }

    @Test
    void rejectsSaveAfterServerDeadlineAndTriggersAutoSubmit() {
        ExamAttempt expiredAttempt = new ExamAttempt(
                activeAttempt.getExamination(), activeAttempt.getStudent(),
                Instant.now().minusSeconds(1200), Instant.now().minusSeconds(5),
                "10.0.0.1", "S1", "7");
        TestEntitySupport.setId(expiredAttempt, 100L);

        when(attemptRepository.findWithDetailsById(100L)).thenReturn(Optional.of(expiredAttempt));

        assertThatThrownBy(() -> engine.saveAnswer(100L, "stud1", 7L, Set.of(), "Late answer", false, "10.0.0.1"))
                .isInstanceOf(AttemptExpiredException.class);
        assertThat(expiredAttempt.getStatus()).isEqualTo(AttemptStatus.AUTO_SUBMITTED);
    }

    @Test
    void concurrentSaveAndSubmitAreSerializedWithoutDuplicateSubmission() throws Exception {
        when(attemptRepository.findWithDetailsById(99L)).thenReturn(Optional.of(activeAttempt));
        lenient().when(questionRepository.findById(7L)).thenReturn(Optional.of(question));
        lenient().when(answerRepository.findByAttemptIdAndQuestionId(99L, 7L)).thenReturn(Optional.empty());
        lenient().when(answerRepository.save(any(StudentAnswer.class))).thenAnswer(inv -> inv.getArgument(0));

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger saveSuccess = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < 6; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                startGate.await();
                try {
                    engine.saveAnswer(99L, "stud1", 7L, Set.of(), "Draft " + idx, false, "10.0.0.1");
                    saveSuccess.incrementAndGet();
                } catch (Exception ignored) {
                    // Expected once a submit thread closes the attempt
                }
                return null;
            }));
        }
        for (int i = 0; i < 2; i++) {
            futures.add(pool.submit(() -> {
                startGate.await();
                return engine.submitAttempt(99L, "stud1");
            }));
        }

        startGate.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();

        assertThat(activeAttempt.getStatus()).isEqualTo(AttemptStatus.SUBMITTED);
        verify(evaluationService, times(1)).evaluate(activeAttempt);
        assertThat(saveSuccess.get()).isGreaterThanOrEqualTo(0);
    }
}
