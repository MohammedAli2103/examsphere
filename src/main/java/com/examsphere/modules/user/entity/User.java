package com.examsphere.modules.user.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.common.exception.ValidationException;
import com.examsphere.modules.user.enums.AccountStatus;
import com.examsphere.modules.user.enums.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Core authentication and authorization principal for ExamSphere.
 */
@Entity
@Table(name = "users")
public class User extends AuditableEntity {

    @Column(name = "username", nullable = false, unique = true, length = 60)
    private String username;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(name = "password_hash", nullable = false, length = 120)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AccountStatus status = AccountStatus.ACTIVE;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts = 0;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    protected User() {
    }

    public User(String username, String email, String fullName, String passwordHash, Role role) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username is required.");
        }
        if (email == null || email.isBlank()) {
            throw new ValidationException("Email is required.");
        }
        this.username = username.trim().toLowerCase();
        this.email = email.trim().toLowerCase();
        this.fullName = fullName.trim();
        this.passwordHash = passwordHash;
        this.role = role;
        this.status = AccountStatus.ACTIVE;
    }

    public void activate() {
        this.status = AccountStatus.ACTIVE;
        this.failedLoginAttempts = 0;
    }

    public void deactivate() {
        this.status = AccountStatus.INACTIVE;
    }

    public void lock() {
        this.status = AccountStatus.LOCKED;
    }

    public void unlock() {
        this.status = AccountStatus.ACTIVE;
        this.failedLoginAttempts = 0;
    }

    public void recordFailedLogin(int maxAttempts) {
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maxAttempts) {
            this.status = AccountStatus.LOCKED;
        }
    }

    public void recordSuccessfulLogin() {
        this.failedLoginAttempts = 0;
        this.lastLoginAt = Instant.now();
    }

    public void updatePasswordHash(String encodedPassword) {
        this.passwordHash = encodedPassword;
    }

    public void updateBasicDetails(String fullName, String email) {
        this.fullName = fullName.trim();
        this.email = email.trim().toLowerCase();
    }

    public boolean isEnabled() {
        return this.status == AccountStatus.ACTIVE;
    }

    public boolean isAccountNonLocked() {
        return this.status != AccountStatus.LOCKED;
    }

    public boolean hasRole(Role targetRole) {
        return this.role == targetRole;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }
}
