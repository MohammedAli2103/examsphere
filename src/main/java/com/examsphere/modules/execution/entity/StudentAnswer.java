package com.examsphere.modules.execution.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.questionbank.entity.Question;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "student_answers", uniqueConstraints = {
        @UniqueConstraint(name = "uk_attempt_question_answer", columnNames = {"attempt_id", "question_id"})
})
public class StudentAnswer extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "student_answer_options", joinColumns = @JoinColumn(name = "student_answer_id"))
    @Column(name = "option_id")
    private Set<Long> selectedOptionIds = new HashSet<>();

    @Column(name = "descriptive_text", columnDefinition = "TEXT")
    private String descriptiveText;

    @Column(name = "marked_for_review", nullable = false)
    private boolean markedForReview = false;

    @Column(name = "answered_at")
    private Instant answeredAt;

    @Column(name = "awarded_marks", precision = 7, scale = 2)
    private BigDecimal awardedMarks;

    @Column(name = "evaluated", nullable = false)
    private boolean evaluated = false;

    @Column(name = "evaluator_remarks", length = 600)
    private String evaluatorRemarks;

    protected StudentAnswer() {
    }

    public StudentAnswer(ExamAttempt attempt, Question question) {
        this.attempt = attempt;
        this.question = question;
    }

    public void updateResponse(Set<Long> optionIds, String descriptiveText, boolean markedForReview, Instant now) {
        this.selectedOptionIds.clear();
        if (optionIds != null) {
            this.selectedOptionIds.addAll(optionIds);
        }
        this.descriptiveText = descriptiveText;
        this.markedForReview = markedForReview;
        this.answeredAt = now;
    }

    public void applyEvaluation(BigDecimal marks, String remarks) {
        this.awardedMarks = marks;
        this.evaluatorRemarks = remarks;
        this.evaluated = true;
    }

    public boolean hasResponse() {
        return !selectedOptionIds.isEmpty()
                || (descriptiveText != null && !descriptiveText.isBlank());
    }

    public ExamAttempt getAttempt() { return attempt; }
    public Question getQuestion() { return question; }
    public Set<Long> getSelectedOptionIds() { return selectedOptionIds; }
    public String getDescriptiveText() { return descriptiveText; }
    public boolean isMarkedForReview() { return markedForReview; }
    public Instant getAnsweredAt() { return answeredAt; }
    public BigDecimal getAwardedMarks() { return awardedMarks; }
    public boolean isEvaluated() { return evaluated; }
    public String getEvaluatorRemarks() { return evaluatorRemarks; }
}
