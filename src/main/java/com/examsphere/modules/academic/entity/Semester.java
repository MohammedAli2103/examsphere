package com.examsphere.modules.academic.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "semesters", uniqueConstraints = {
        @UniqueConstraint(name = "uk_semester_course_num_year", columnNames = {"course_id", "semester_number", "academic_year"})
})
public class Semester extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "semester_number", nullable = false)
    private int semesterNumber;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected Semester() {
    }

    public Semester(Course course, int semesterNumber, String academicYear) {
        this.course = course;
        this.semesterNumber = semesterNumber;
        this.academicYear = academicYear.trim();
        this.active = true;
    }

    public Course getCourse() {
        return course;
    }

    public int getSemesterNumber() {
        return semesterNumber;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDisplayLabel() {
        return course.getCode() + " - Sem " + semesterNumber + " (" + academicYear + ")";
    }
}
