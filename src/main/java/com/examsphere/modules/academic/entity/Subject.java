package com.examsphere.modules.academic.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "subjects")
public class Subject extends AuditableEntity {

    @Column(name = "code", nullable = false, unique = true, length = 30)
    private String code;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "credits", nullable = false)
    private int credits;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @Column(name = "description", length = 400)
    private String description;

    protected Subject() {
    }

    public Subject(String code, String name, int credits, Semester semester, String description) {
        this.code = code.trim().toUpperCase();
        this.name = name.trim();
        this.credits = credits;
        this.semester = semester;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public int getCredits() {
        return credits;
    }

    public Semester getSemester() {
        return semester;
    }

    public String getDescription() {
        return description;
    }
}
