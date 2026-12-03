package com.examsphere.modules.paperbuilder.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.questionbank.entity.Question;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

@Entity
@Table(name = "question_paper_items", uniqueConstraints = {
        @UniqueConstraint(name = "uk_paper_question", columnNames = {"question_paper_id", "question_id"})
})
public class QuestionPaperItem extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_paper_id", nullable = false)
    private QuestionPaper questionPaper;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id", nullable = false)
    private Question question;

    @Column(name = "item_order", nullable = false)
    private int itemOrder;

    @Column(name = "allocated_marks", nullable = false, precision = 7, scale = 2)
    private BigDecimal allocatedMarks;

    protected QuestionPaperItem() {
    }

    public QuestionPaperItem(QuestionPaper questionPaper,
                             Question question,
                             int itemOrder,
                             BigDecimal allocatedMarks) {
        this.questionPaper = questionPaper;
        this.question = question;
        this.itemOrder = itemOrder;
        this.allocatedMarks = allocatedMarks;
    }

    public QuestionPaper getQuestionPaper() {
        return questionPaper;
    }

    public Question getQuestion() {
        return question;
    }

    public int getItemOrder() {
        return itemOrder;
    }

    public void setItemOrder(int itemOrder) {
        this.itemOrder = itemOrder;
    }

    public BigDecimal getAllocatedMarks() {
        return allocatedMarks;
    }

    public void setAllocatedMarks(BigDecimal allocatedMarks) {
        this.allocatedMarks = allocatedMarks;
    }
}
