package com.examsphere.modules.questionbank.entity;

import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "descriptive_questions")
public class DescriptiveQuestion extends Question {

    @Column(name = "evaluation_rubric", nullable = false, columnDefinition = "TEXT")
    private String evaluationRubric;

    @Column(name = "max_word_count")
    private Integer maxWordCount;

    protected DescriptiveQuestion() {
    }

    public DescriptiveQuestion(Subject subject,
                               FacultyProfile author,
                               DifficultyLevel difficultyLevel,
                               String topic,
                               String promptText,
                               BigDecimal maxMarks,
                               String evaluationRubric,
                               Integer maxWordCount) {
        super(subject, author, QuestionType.DESCRIPTIVE, difficultyLevel, topic, promptText, maxMarks);
        this.evaluationRubric = evaluationRubric == null ? "" : evaluationRubric.trim();
        this.maxWordCount = maxWordCount;
    }

    public void updateDescriptiveSettings(String evaluationRubric, Integer maxWordCount) {
        this.evaluationRubric = evaluationRubric == null ? "" : evaluationRubric.trim();
        this.maxWordCount = maxWordCount;
    }

    @Override
    public boolean isAutoGradable() {
        return false;
    }

    @Override
    public void validateStructure() {
        if (getMaxMarks() == null || getMaxMarks().compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Descriptive question max marks must be greater than zero.");
        }
        if (evaluationRubric == null || evaluationRubric.isBlank()) {
            throw new ValidationException("Descriptive questions require an evaluation rubric.");
        }
        if (maxWordCount != null && maxWordCount < 10) {
            throw new ValidationException("Max word count must be at least 10 words if specified.");
        }
    }

    public String getEvaluationRubric() {
        return evaluationRubric;
    }

    public Integer getMaxWordCount() {
        return maxWordCount;
    }
}
