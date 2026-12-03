package com.examsphere.modules.exam.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.common.exception.ExamStateException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.exam.enums.EligibilityType;
import com.examsphere.modules.exam.enums.ExamStatus;
import com.examsphere.modules.examsecurity.entity.SecurityPolicy;
import com.examsphere.modules.paperbuilder.entity.QuestionPaper;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "examinations")
public class Examination extends AuditableEntity {

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_paper_id", nullable = false)
    private QuestionPaper questionPaper;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_faculty_id", nullable = false)
    private FacultyProfile createdByFaculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "security_policy_id", nullable = false)
    private SecurityPolicy securityPolicy;

    @Column(name = "window_start", nullable = false)
    private Instant windowStart;

    @Column(name = "window_end", nullable = false)
    private Instant windowEnd;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Column(name = "total_marks", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalMarks;

    @Column(name = "passing_marks", nullable = false, precision = 8, scale = 2)
    private BigDecimal passingMarks;

    @Column(name = "negative_marking_enabled", nullable = false)
    private boolean negativeMarkingEnabled = true;

    @Column(name = "randomize_questions", nullable = false)
    private boolean randomizeQuestions = false;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ExamStatus status = ExamStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "eligibility_type", nullable = false, length = 30)
    private EligibilityType eligibilityType = EligibilityType.ALL_ENROLLED;

    @Column(name = "eligible_section_id")
    private Long eligibleSectionId;

    protected Examination() {
    }

    public Examination(String title,
                       Subject subject,
                       QuestionPaper questionPaper,
                       FacultyProfile createdByFaculty,
                       SecurityPolicy securityPolicy,
                       Instant windowStart,
                       Instant windowEnd,
                       int durationMinutes,
                       BigDecimal passingMarks,
                       boolean negativeMarkingEnabled,
                       boolean randomizeQuestions,
                       String instructions,
                       EligibilityType eligibilityType,
                       Long eligibleSectionId) {
        if (windowStart == null || windowEnd == null || !windowEnd.isAfter(windowStart)) {
            throw new ValidationException("Examination end time must be after start time.");
        }
        if (durationMinutes < 1 || durationMinutes > 480) {
            throw new ValidationException("Duration must be between 1 and 480 minutes.");
        }
        BigDecimal paperMarks = questionPaper.getTotalMarks();
        if (passingMarks == null || passingMarks.compareTo(BigDecimal.ZERO) < 0 || passingMarks.compareTo(paperMarks) > 0) {
            throw new ValidationException("Passing marks must be between 0 and total marks (" + paperMarks + ").");
        }
        this.title = title.trim();
        this.subject = subject;
        this.questionPaper = questionPaper;
        this.createdByFaculty = createdByFaculty;
        this.securityPolicy = securityPolicy;
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
        this.durationMinutes = durationMinutes;
        this.totalMarks = paperMarks;
        this.passingMarks = passingMarks;
        this.negativeMarkingEnabled = negativeMarkingEnabled;
        this.randomizeQuestions = randomizeQuestions;
        this.instructions = instructions;
        this.eligibilityType = eligibilityType == null ? EligibilityType.ALL_ENROLLED : eligibilityType;
        this.eligibleSectionId = eligibleSectionId;
        this.status = ExamStatus.DRAFT;
    }

    public void publish() {
        if (this.status != ExamStatus.DRAFT) {
            throw new ExamStateException("Only DRAFT examinations can be published.");
        }
        if (!questionPaper.isFinalized()) {
            throw new ValidationException("Question paper must be finalized before publishing the examination.");
        }
        this.status = ExamStatus.PUBLISHED;
    }

    public void markResultsPublished() {
        if (this.status == ExamStatus.DRAFT) {
            throw new ExamStateException("Cannot publish results for an unpublished exam.");
        }
        this.status = ExamStatus.RESULTS_PUBLISHED;
    }

    public boolean isWindowOpenAt(Instant now) {
        return (status == ExamStatus.PUBLISHED || status == ExamStatus.COMPLETED)
                && !now.isBefore(windowStart)
                && now.isBefore(windowEnd);
    }

    public String getTitle() { return title; }
    public Subject getSubject() { return subject; }
    public QuestionPaper getQuestionPaper() { return questionPaper; }
    public FacultyProfile getCreatedByFaculty() { return createdByFaculty; }
    public SecurityPolicy getSecurityPolicy() { return securityPolicy; }
    public Instant getWindowStart() { return windowStart; }
    public Instant getWindowEnd() { return windowEnd; }
    public int getDurationMinutes() { return durationMinutes; }
    public BigDecimal getTotalMarks() { return totalMarks; }
    public BigDecimal getPassingMarks() { return passingMarks; }
    public boolean isNegativeMarkingEnabled() { return negativeMarkingEnabled; }
    public boolean isRandomizeQuestions() { return randomizeQuestions; }
    public String getInstructions() { return instructions; }
    public ExamStatus getStatus() { return status; }
    public EligibilityType getEligibilityType() { return eligibilityType; }
    public Long getEligibleSectionId() { return eligibleSectionId; }
}
