package com.examsphere.modules.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "admin_profiles")
public class AdminProfile extends AcademicProfile {

    @Column(name = "admin_code", nullable = false, unique = true, length = 40)
    private String adminCode;

    @Column(name = "office_title", length = 100)
    private String officeTitle;

    protected AdminProfile() {
    }

    public AdminProfile(User user, String adminCode, String officeTitle) {
        super(user);
        this.adminCode = adminCode;
        this.officeTitle = officeTitle;
    }

    @Override
    public String getDisplayIdentifier() {
        return adminCode;
    }

    public String getAdminCode() {
        return adminCode;
    }

    public String getOfficeTitle() {
        return officeTitle;
    }

    public void setOfficeTitle(String officeTitle) {
        this.officeTitle = officeTitle;
    }
}
