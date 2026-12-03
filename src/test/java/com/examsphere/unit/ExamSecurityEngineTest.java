package com.examsphere.unit;

import com.examsphere.modules.academic.entity.Course;
import com.examsphere.modules.academic.entity.Department;
import com.examsphere.modules.academic.entity.Semester;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.audit.service.AuditService;
import com.examsphere.modules.common.TestEntitySupport;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.examsecurity.entity.SecurityEvent;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.examsecurity.enums.SecurityEventType;
import com.examsphere.modules.examsecurity.repository.SecurityEventRepository;
import com.examsphere.modules.examsecurity.service.ExamSecurityEngine;
import com.examsphere.modules.examsecurity.service.PolicyAutoSubmitEvent;
import com.examsphere.modules.execution.entity.ExamAttempt;
import com.examsphere.modules.execution.repository.ExamAttemptRepository;
import com.examsphere.modules.execution.service.AttemptLockManager;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.questionbank.entity.DescriptiveQuestion;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.user.entity.FacultyProfile;
import com.examsphere.modules.user.entity.StudentProfile;
import com.examsphere.modules.user.entity.User;
import com.examsphere.modules.user.enums.Role;
import com.examsphere.security.SessionTrackingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamSecurityEngineTest {

    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private SecurityEventRepository eventRepository;
    @Mock private SessionTrackingService sessionTrackingService;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private AuditService auditService;

    private ExamSecurityEngine securityEngine;
    private ExamAttempt attempt;

    @BeforeEach
    void setUp() {
        securityEngine = new ExamSecurityEngine(
                attemptRepository, eventRepository, new AttemptLockManager(),
                sessionTrackingService, eventPublisher, auditService
        );

        Department dept = new Department("CSE", "CS", "");
        Course course = new Course("BTECH", "B.Tech", 8, dept);
        Semester sem = new Semester(course, 4, "2026-27");
        Subject sub = new Subject("CS401", "Java", 4, sem, "");
        FacultyProfile fac = new FacultyProfile(new User("prof", "p@e.edu", "Prof", "h", Role.FACULTY), "F1", "Prof", null);
        DescriptiveQuestion q = new DescriptiveQuestion(sub, fac, DifficultyLevel.EASY, "T", "P", new BigDecimal("10"), "R", 100);
        TestEntitySupport.setId(q, 1L);
        QuestionPaper paper = new QuestionPaper("P1", sub, fac, "");
        paper.addQuestion(q, new BigDecimal("10"));
        paper.finalizePaper();

        SecurityPolicy policy = new SecurityPolicy("Strict", 3, 5, true, true, true, true, true, true, 1200L, 15, true, true);
        Examination exam = new Examination("Midterm", sub, paper, fac, policy,
                Instant.now().minus(5, ChronoUnit.MINUTES), Instant.now().plus(55, ChronoUnit.MINUTES),
                60, new BigDecimal("4"), true, false, "", EligibilityType.ALL_ENROLLED, null);

        StudentProfile student = new StudentProfile(new User("stud1", "s1@e.edu", "S1", "h", Role.STUDENT), "STU-1", 2026);
        attempt = new ExamAttempt(exam, student, Instant.now(), Instant.now().plus(60, ChronoUnit.MINUTES), "10.0.0.1", "SESS1", "1");
        TestEntitySupport.setId(attempt, 42L);
    }

    @Test
    void escalatesFromWarningToPolicyAutoSubmitAtThreshold() {
        when(attemptRepository.findWithDetailsById(42L)).thenReturn(Optional.of(attempt));

        var r1 = securityEngine.processSignal(42L, "stud1", SecurityEventType.TAB_SWITCH, "t1", "hidden", "10.0.0.1", "SESS1");
        assertThat(r1.violationScore()).isEqualTo(2);
        assertThat(r1.warningIssued()).isFalse();
        assertThat(r1.autoSubmitted()).isFalse();

        var r2 = securityEngine.processSignal(42L, "stud1", SecurityEventType.FOCUS_LOSS, "t2", "blur", "10.0.0.1", "SESS1");
        assertThat(r2.violationScore()).isEqualTo(3);
        assertThat(r2.warningIssued()).isTrue();
        assertThat(r2.autoSubmitted()).isFalse();

        var r3 = securityEngine.processSignal(42L, "stud1", SecurityEventType.PASTE_ATTEMPT, "t3", "paste", "10.0.0.1", "SESS1");
        assertThat(r3.violationScore()).isEqualTo(6);
        assertThat(r3.autoSubmitted()).isTrue();

        verify(eventPublisher).publishEvent(any(PolicyAutoSubmitEvent.class));
    }

    @Test
    void treatsHeartbeatGapAsNonPunitiveNetworkInterruption() {
        attempt.updateHeartbeat("10.0.0.1", "SESS1", Instant.now().minusSeconds(120));
        when(attemptRepository.findWithDetailsById(42L)).thenReturn(Optional.of(attempt));
        when(sessionTrackingService.hasConcurrentSessions("stud1")).thenReturn(false);

        var res = securityEngine.processSignal(42L, "stud1", SecurityEventType.HEARTBEAT, "t", "ping", "10.0.0.1", "SESS1");

        assertThat(res.violationScore()).isEqualTo(0);
        assertThat(res.autoSubmitted()).isFalse();
        verify(eventRepository).save(any(SecurityEvent.class));
        verify(eventPublisher, never()).publishEvent(any(PolicyAutoSubmitEvent.class));
    }
}
