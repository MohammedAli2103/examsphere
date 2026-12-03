package com.examsphere.modules.academic.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "courses")
public class Course extends AuditableEntity {

    @Column(name = "code", nullable = false, unique = true, length = 25)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "duration_semesters", nullable = false)
    private int durationSemesters;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    protected Course() {
    }

    public Course(String code, String name, int durationSemesters, Department department) {
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.durationSemesters = durationSemesters;
        this.department = department;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getDurationSemesters() {
        return durationSemesters;
    }

    public Department getDepartment() {
        return department;
    }
}
