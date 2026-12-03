package com.examsphere.modules.questionbank.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "question_options")
public class QuestionOption extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mcq_question_id", nullable = false)
    private McqQuestion mcqQuestion;

    @Column(name = "option_text", nullable = false, length = 500)
    private String optionText;

    @Column(name = "correct", nullable = false)
    private boolean correct;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected QuestionOption() {
    }

    public QuestionOption(McqQuestion mcqQuestion, String optionText, boolean correct, int displayOrder) {
        this.mcqQuestion = mcqQuestion;
        this.optionText = optionText.trim();
        this.correct = correct;
        this.displayOrder = displayOrder;
    }

    public McqQuestion getMcqQuestion() {
        return mcqQuestion;
    }

    public String getOptionText() {
        return optionText;
    }

    public boolean isCorrect() {
        return correct;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }
}
