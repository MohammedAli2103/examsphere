package com.examsphere.modules.execution.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.common.exception.ExamStateException;
import com.examsphere.modules.exam.entity.Examination;
import com.examsphere.modules.execution.enums.AttemptStatus;
import com.examsphere.modules.user.entity.StudentProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Duration;
import java.time.Instant;

@Entity
@Table(name = "exam_attempts", uniqueConstraints = {
        @UniqueConstraint(name = "uk_exam_student_attempt", columnNames = {"examination_id", "student_id"})
})
public class ExamAttempt extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_id", nullable = false)
    private Examination examination;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private AttemptStatus status = AttemptStatus.IN_PROGRESS;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "initial_ip", length = 64)
    private String initialIp;

    @Column(name = "last_known_ip", length = 64)
    private String lastKnownIp;

    @Column(name = "active_session_id", length = 128)
    private String activeSessionId;

    @Column(name = "last_heartbeat_at")
    private Instant lastHeartbeatAt;

    @Column(name = "last_answer_saved_at")
    private Instant lastAnswerSavedAt;

    @Column(name = "question_order_csv", length = 2000)
    private String questionOrderCsv;

    @Column(name = "violation_score", nullable = false)
    private int violationScore = 0;

    @Column(name = "warning_count", nullable = false)
    private int warningCount = 0;

    protected ExamAttempt() {
    }

    public ExamAttempt(Examination examination,
                       StudentProfile student,
                       Instant startedAt,
                       Instant expiresAt,
                       String initialIp,
                       String activeSessionId,
                       String questionOrderCsv) {
        this.examination = examination;
        this.student = student;
        this.startedAt = startedAt;
        this.expiresAt = expiresAt;
        this.initialIp = initialIp;
        this.lastKnownIp = initialIp;
        this.activeSessionId = activeSessionId;
        this.lastHeartbeatAt = startedAt;
        this.questionOrderCsv = questionOrderCsv;
        this.status = AttemptStatus.IN_PROGRESS;
    }

    public boolean isInProgress() {
        return this.status == AttemptStatus.IN_PROGRESS;
    }

    public boolean isExpiredAt(Instant now) {
        return now.isAfter(expiresAt);
    }

    public long getRemainingSecondsAt(Instant now) {
        if (!isInProgress() || now.isAfter(expiresAt)) {
            return 0L;
        }
        return Duration.between(now, expiresAt).getSeconds();
    }

    public void markSubmitted(AttemptStatus terminalStatus, Instant now) {
        if (!isInProgress()) {
            throw new ExamStateException("Attempt is already finalized with status: " + status);
        }
        if (terminalStatus == AttemptStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Terminal status cannot be IN_PROGRESS.");
        }
        this.status = terminalStatus;
        this.submittedAt = now;
    }

    public void updateHeartbeat(String observedIp, String sessionId, Instant now) {
        this.lastHeartbeatAt = now;
        if (observedIp != null && !observedIp.isBlank()) {
            this.lastKnownIp = observedIp;
        }
        if (sessionId != null && !sessionId.isBlank()) {
            this.activeSessionId = sessionId;
        }
    }

    public void recordAnswerSaved(Instant now) {
        this.lastAnswerSavedAt = now;
    }

    public void addViolationPoints(int points, int warningThreshold) {
        this.violationScore += Math.max(0, points);
        if (points > 0 && this.violationScore >= warningThreshold) {
            this.warningCount++;
        }
    }

    public Examination getExamination() { return examination; }
    public StudentProfile getStudent() { return student; }
    public AttemptStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public String getInitialIp() { return initialIp; }
    public String getLastKnownIp() { return lastKnownIp; }
    public String getActiveSessionId() { return activeSessionId; }
    public Instant getLastHeartbeatAt() { return lastHeartbeatAt; }
    public Instant getLastAnswerSavedAt() { return lastAnswerSavedAt; }
    public String getQuestionOrderCsv() { return questionOrderCsv; }
    public int getViolationScore() { return violationScore; }
    public int getWarningCount() { return warningCount; }
}
