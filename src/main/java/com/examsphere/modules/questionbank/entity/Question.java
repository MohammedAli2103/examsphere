package com.examsphere.modules.questionbank.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.questionbank.enums.DifficultyLevel;
import com.examsphere.modules.questionbank.enums.QuestionType;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Abstract polymorphic root of ExamSphere's question hierarchy using JOINED inheritance.
 */
@Entity
@Table(name = "questions")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Question extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_faculty_id", nullable = false)
    private FacultyProfile author;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 25)
    private QuestionType questionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "difficulty_level", nullable = false, length = 20)
    private DifficultyLevel difficultyLevel;

    @Column(name = "topic", nullable = false, length = 120)
    private String topic;

    @Column(name = "prompt_text", nullable = false, columnDefinition = "TEXT")
    private String promptText;

    @Column(name = "max_marks", nullable = false, precision = 7, scale = 2)
    private BigDecimal maxMarks;

    @Column(name = "attachment_path", length = 255)
    private String attachmentPath;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected Question() {
    }

    protected Question(Subject subject,
                       FacultyProfile author,
                       QuestionType questionType,
                       DifficultyLevel difficultyLevel,
                       String topic,
                       String promptText,
                       BigDecimal maxMarks) {
        this.subject = subject;
        this.author = author;
        this.questionType = questionType;
        this.difficultyLevel = difficultyLevel;
        this.topic = topic.trim();
        this.promptText = promptText.trim();
        this.maxMarks = maxMarks;
        this.active = true;
    }

    public abstract boolean isAutoGradable();

    public abstract void validateStructure();

    public void updateCommonFields(DifficultyLevel difficultyLevel,
                                   String topic,
                                   String promptText,
                                   BigDecimal maxMarks) {
        this.difficultyLevel = difficultyLevel;
        this.topic = topic.trim();
        this.promptText = promptText.trim();
        this.maxMarks = maxMarks;
    }

    public void toggleActive() {
        this.active = !this.active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Subject getSubject() {
        return subject;
    }

    public FacultyProfile getAuthor() {
        return author;
    }

    public QuestionType getQuestionType() {
        return questionType;
    }

    protected void setQuestionType(QuestionType questionType) {
        this.questionType = questionType;
    }

    public DifficultyLevel getDifficultyLevel() {
        return difficultyLevel;
    }

    public String getTopic() {
        return topic;
    }

    public String getPromptText() {
        return promptText;
    }

    public BigDecimal getMaxMarks() {
        return maxMarks;
    }

    public String getAttachmentPath() {
        return attachmentPath;
    }

    public void setAttachmentPath(String attachmentPath) {
        this.attachmentPath = attachmentPath;
    }

    public boolean isActive() {
        return active;
    }
}
