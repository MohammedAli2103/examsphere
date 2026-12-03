package com.examsphere.modules.user.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.OneToOne;

/**
 * Abstract institutional profile hierarchy shared by Admin, Faculty, and Student profiles.
 */
@MappedSuperclass
public abstract class AcademicProfile extends AuditableEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    protected AcademicProfile() {
    }

    protected AcademicProfile(User user) {
        this.user = user;
    }

    public User getUser() {
        return user;
    }

    public abstract String getDisplayIdentifier();
}
