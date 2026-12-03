package com.examsphere.modules.questionbank.entity;

import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "mcq_questions")
public class McqQuestion extends Question {

    @Column(name = "allow_multiple", nullable = false)
    private boolean allowMultiple;

    @Column(name = "negative_marks", nullable = false, precision = 6, scale = 2)
    private BigDecimal negativeMarks = BigDecimal.ZERO;

    @Column(name = "partial_marking", nullable = false)
    private boolean partialMarking = false;

    @OneToMany(mappedBy = "mcqQuestion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("displayOrder ASC")
    private List<QuestionOption> options = new ArrayList<>();

    protected McqQuestion() {
    }

    public McqQuestion(Subject subject,
                       FacultyProfile author,
                       DifficultyLevel difficultyLevel,
                       String topic,
                       String promptText,
                       BigDecimal maxMarks,
                       boolean allowMultiple,
                       BigDecimal negativeMarks,
                       boolean partialMarking) {
        super(subject, author,
                allowMultiple ? QuestionType.MCQ_MULTIPLE : QuestionType.MCQ_SINGLE,
                difficultyLevel, topic, promptText, maxMarks);
        this.allowMultiple = allowMultiple;
        this.negativeMarks = negativeMarks == null ? BigDecimal.ZERO : negativeMarks;
        this.partialMarking = allowMultiple && partialMarking;
    }

    public void replaceOptions(List<OptionDraft> drafts) {
        this.options.clear();
        int order = 1;
        for (OptionDraft draft : drafts) {
            this.options.add(new QuestionOption(this, draft.text(), draft.correct(), order++));
        }
    }

    public void updateMcqSettings(boolean allowMultiple, BigDecimal negativeMarks, boolean partialMarking) {
        this.allowMultiple = allowMultiple;
        this.negativeMarks = negativeMarks == null ? BigDecimal.ZERO : negativeMarks;
        this.partialMarking = allowMultiple && partialMarking;
        setQuestionType(allowMultiple ? QuestionType.MCQ_MULTIPLE : QuestionType.MCQ_SINGLE);
    }

    @Override
    public boolean isAutoGradable() {
        return true;
    }

    @Override
    public void validateStructure() {
        if (getMaxMarks() == null || getMaxMarks().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Question max marks must be greater than zero.");
        }
        if (negativeMarks.compareTo(BigDecimal.ZERO) < 0 || negativeMarks.compareTo(getMaxMarks()) > 0) {
            throw new ValidationException("Negative marks must be between 0 and max marks.");
        }
        if (options.size() < 2) {
            throw new ValidationException("MCQ questions require at least 2 options.");
        }
        long correctCount = options.stream().filter(QuestionOption::isCorrect).count();
        if (correctCount == 0) {
            throw new ValidationException("MCQ questions require at least 1 correct option.");
        }
        if (!allowMultiple && correctCount > 1) {
            throw new ValidationException("Single-choice MCQ cannot have multiple correct options.");
        }
    }

    public boolean isAllowMultiple() {
        return allowMultiple;
    }

    public BigDecimal getNegativeMarks() {
        return negativeMarks;
    }

    public boolean isPartialMarking() {
        return partialMarking;
    }

    public List<QuestionOption> getOptions() {
        return Collections.unmodifiableList(options);
    }

    public record OptionDraft(String text, boolean correct) {
    }
}
