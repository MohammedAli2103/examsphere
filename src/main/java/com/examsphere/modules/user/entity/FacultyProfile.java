package com.examsphere.modules.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "faculty_profiles")
public class FacultyProfile extends AcademicProfile {

    @Column(name = "employee_code", nullable = false, unique = true, length = 40)
    private String employeeCode;

    @Column(name = "designation", length = 100)
    private String designation;

    @Column(name = "department_id")
    private Long departmentId;

    protected FacultyProfile() {
    }

    public FacultyProfile(User user, String employeeCode, String designation, Long departmentId) {
        super(user);
        this.employeeCode = employeeCode;
        this.designation = designation;
        this.departmentId = departmentId;
    }

    @Override
    public String getDisplayIdentifier() {
        return employeeCode;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getDesignation() {
        return designation;
    }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }
}
