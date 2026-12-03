package com.examsphere.modules.paperbuilder.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.common.exception.ExamStateException;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.questionbank.entity.Question;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "question_papers")
public class QuestionPaper extends AuditableEntity {

    @Column(name = "title", nullable = false, length = 180)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_faculty_id", nullable = false)
    private FacultyProfile createdByFaculty;

    @Column(name = "instructions", columnDefinition = "TEXT")
    private String instructions;

    @Column(name = "total_marks", nullable = false, precision = 8, scale = 2)
    private BigDecimal totalMarks = BigDecimal.ZERO;

    @Column(name = "finalized", nullable = false)
    private boolean finalized = false;

    @OneToMany(mappedBy = "questionPaper", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("itemOrder ASC")
    private List<QuestionPaperItem> items = new ArrayList<>();

    protected QuestionPaper() {
    }

    public QuestionPaper(String title, Subject subject, FacultyProfile createdByFaculty, String instructions) {
        this.title = title.trim();
        this.subject = subject;
        this.createdByFaculty = createdByFaculty;
        this.instructions = instructions;
    }

    public void addQuestion(Question question, BigDecimal allocatedMarks) {
        ensureNotFinalized();
        boolean duplicate = items.stream().anyMatch(item -> item.getQuestion().getId().equals(question.getId()));
        if (duplicate) {
            throw new ValidationException("Question is already in this question paper.");
        }
        int nextOrder = items.size() + 1;
        items.add(new QuestionPaperItem(this, question, nextOrder, allocatedMarks));
        recalculateTotalMarks();
    }

    public void removeItem(Long itemId) {
        ensureNotFinalized();
        items.removeIf(item -> item.getId().equals(itemId));
        normalizeOrders();
        recalculateTotalMarks();
    }

    public void moveItem(Long itemId, int direction) {
        ensureNotFinalized();
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId().equals(itemId)) {
                int target = i + direction;
                if (target >= 0 && target < items.size()) {
                    Collections.swap(items, i, target);
                    normalizeOrders();
                }
                return;
            }
        }
    }

    public void recalculateTotalMarks() {
        this.totalMarks = items.stream()
                .map(QuestionPaperItem::getAllocatedMarks)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void finalizePaper() {
        if (items.isEmpty()) {
            throw new ValidationException("Cannot finalize an empty question paper.");
        }
        recalculateTotalMarks();
        if (totalMarks.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Question paper total marks must exceed zero.");
        }
        this.finalized = true;
    }

    private void normalizeOrders() {
        for (int i = 0; i < items.size(); i++) {
            items.get(i).setItemOrder(i + 1);
        }
    }

    private void ensureNotFinalized() {
        if (finalized) {
            throw new ExamStateException("Finalized question papers cannot be modified.");
        }
    }

    public String getTitle() {
        return title;
    }

    public Subject getSubject() {
        return subject;
    }

    public FacultyProfile getCreatedByFaculty() {
        return createdByFaculty;
    }

    public String getInstructions() {
        return instructions;
    }

    public BigDecimal getTotalMarks() {
        return totalMarks;
    }

    public boolean isFinalized() {
        return finalized;
    }

    public List<QuestionPaperItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
