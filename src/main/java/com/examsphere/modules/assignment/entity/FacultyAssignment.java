package com.examsphere.modules.assignment.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.academic.entity.Section;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.user.entity.FacultyProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "faculty_assignments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_faculty_subject_section", columnNames = {"faculty_id", "subject_id", "section_id"})
})
public class FacultyAssignment extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "faculty_id", nullable = false)
    private FacultyProfile faculty;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "section_id", nullable = false)
    private Section section;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt;

    protected FacultyAssignment() {
    }

    public FacultyAssignment(FacultyProfile faculty, Subject subject, Section section) {
        this.faculty = faculty;
        this.subject = subject;
        this.section = section;
        this.active = true;
        this.assignedAt = Instant.now();
    }

    public FacultyProfile getFaculty() {
        return faculty;
    }

    public Subject getSubject() {
        return subject;
    }

    public Section getSection() {
        return section;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
