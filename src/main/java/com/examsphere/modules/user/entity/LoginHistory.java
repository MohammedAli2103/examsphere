package com.examsphere.modules.user.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "login_history")
public class LoginHistory extends AuditableEntity {

    @Column(name = "username", nullable = false, length = 60)
    private String username;

    @Column(name = "success", nullable = false)
    private boolean success;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Column(name = "session_id", length = 128)
    private String sessionId;

    @Column(name = "failure_reason", length = 200)
    private String failureReason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected LoginHistory() {
    }

    public LoginHistory(String username,
                        boolean success,
                        String ipAddress,
                        String userAgent,
                        String sessionId,
                        String failureReason) {
        this.username = username;
        this.success = success;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.sessionId = sessionId;
        this.failureReason = failureReason;
        this.occurredAt = Instant.now();
    }

    public String getUsername() {
        return username;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
