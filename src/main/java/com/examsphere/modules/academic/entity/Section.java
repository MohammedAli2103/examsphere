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
@Table(name = "sections", uniqueConstraints = {
        @UniqueConstraint(name = "uk_section_semester_name", columnNames = {"semester_id", "name"})
})
public class Section extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "semester_id", nullable = false)
    private Semester semester;

    @Column(name = "name", nullable = false, length = 30)
    private String name;

    protected Section() {
    }

    public Section(Semester semester, String name) {
        this.semester = semester;
        this.name = name.trim().toUpperCase();
    }

    public Semester getSemester() {
        return semester;
    }

    public String getName() {
        return name;
    }
}
