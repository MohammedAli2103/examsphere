package com.examsphere.modules.result.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.execution.entity.ExamAttempt;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Entity
@Table(name = "exam_results")
public class ExamResult extends AuditableEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false, unique = true)
    private ExamAttempt attempt;

    @Column(name = "total_obtained_marks", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalObtainedMarks = BigDecimal.ZERO;

    @Column(name = "total_max_marks", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalMaxMarks = BigDecimal.ZERO;

    @Column(name = "percentage", nullable = false, precision = 6, scale = 2)
    private BigDecimal percentage = BigDecimal.ZERO;

    @Column(name = "grade", nullable = false, length = 10)
    private String grade = "F";

    @Column(name = "passed", nullable = false)
    private boolean passed = false;

    @Column(name = "pending_manual_evaluation", nullable = false)
    private boolean pendingManualEvaluation = false;

    @Column(name = "published", nullable = false)
    private boolean published = false;

    @Column(name = "published_at")
    private Instant publishedAt;

    protected ExamResult() {
    }

    public ExamResult(ExamAttempt attempt) {
        this.attempt = attempt;
    }

    public void updateScores(BigDecimal obtained,
                             BigDecimal maxMarks,
                             BigDecimal passingMarks,
                             boolean pendingManual) {
        this.totalObtainedMarks = obtained.max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        this.totalMaxMarks = maxMarks.setScale(2, RoundingMode.HALF_UP);
        this.percentage = maxMarks.compareTo(BigDecimal.ZERO) > 0
                ? this.totalObtainedMarks.multiply(BigDecimal.valueOf(100))
                        .divide(maxMarks, 2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        this.pendingManualEvaluation = pendingManual;
        this.passed = !pendingManual && this.totalObtainedMarks.compareTo(passingMarks) >= 0;
        this.grade = computeGrade(this.percentage, this.passed);
    }

    public void publish(Instant now) {
        this.published = true;
        this.publishedAt = now;
    }

    private String computeGrade(BigDecimal pct, boolean pass) {
        if (!pass) {
            return "F";
        }
        double val = pct.doubleValue();
        if (val >= 90.0) return "A+";
        if (val >= 80.0) return "A";
        if (val >= 70.0) return "B+";
        if (val >= 60.0) return "B";
        if (val >= 50.0) return "C";
        return "D";
    }

    public ExamAttempt getAttempt() { return attempt; }
    public BigDecimal getTotalObtainedMarks() { return totalObtainedMarks; }
    public BigDecimal getTotalMaxMarks() { return totalMaxMarks; }
    public BigDecimal getPercentage() { return percentage; }
    public String getGrade() { return grade; }
    public boolean isPassed() { return passed; }
    public boolean isPendingManualEvaluation() { return pendingManualEvaluation; }
    public boolean isPublished() { return published; }
    public Instant getPublishedAt() { return publishedAt; }
}
