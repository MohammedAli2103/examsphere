package com.examsphere.modules.enrollment.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.academic.entity.Subject;
import com.examsphere.modules.enrollment.enums.EnrollmentStatus;
import com.examsphere.modules.user.entity.StudentProfile;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "student_enrollments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_student_subject_enrollment", columnNames = {"student_id", "subject_id"})
})
public class StudentEnrollment extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;

    @Column(name = "enrolled_at", nullable = false)
    private Instant enrolledAt;

    protected StudentEnrollment() {
    }

    public StudentEnrollment(StudentProfile student, Subject subject) {
        this.student = student;
        this.subject = subject;
        this.status = EnrollmentStatus.ACTIVE;
        this.enrolledAt = Instant.now();
    }

    public void drop() {
        this.status = EnrollmentStatus.DROPPED;
    }

    public void activate() {
        this.status = EnrollmentStatus.ACTIVE;
    }

    public StudentProfile getStudent() {
        return student;
    }

    public Subject getSubject() {
        return subject;
    }

    public EnrollmentStatus getStatus() {
        return status;
    }

    public Instant getEnrolledAt() {
        return enrolledAt;
    }
}
