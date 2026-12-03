package com.examsphere.modules.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_profiles")
public class StudentProfile extends AcademicProfile {

    @Column(name = "roll_number", nullable = false, unique = true, length = 40)
    private String rollNumber;

    @Column(name = "admission_year", nullable = false)
    private Integer admissionYear;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "course_id")
    private Long courseId;

    @Column(name = "semester_id")
    private Long semesterId;

    @Column(name = "section_id")
    private Long sectionId;

    protected StudentProfile() {
    }

    public StudentProfile(User user, String rollNumber, Integer admissionYear) {
        super(user);
        this.rollNumber = rollNumber;
        this.admissionYear = admissionYear;
    }

    @Override
    public String getDisplayIdentifier() {
        return rollNumber;
    }

    public String getRollNumber() {
        return rollNumber;
    }

    public Integer getAdmissionYear() {
        return admissionYear;
    }

    public void setAdmissionYear(Integer admissionYear) {
        this.admissionYear = admissionYear;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public Long getCourseId() {
        return courseId;
    }

    public void setCourseId(Long courseId) {
        this.courseId = courseId;
    }

    public Long getSemesterId() {
        return semesterId;
    }

    public void setSemesterId(Long semesterId) {
        this.semesterId = semesterId;
    }

    public Long getSectionId() {
        return sectionId;
    }

    public void setSectionId(Long sectionId) {
        this.sectionId = sectionId;
    }
}
