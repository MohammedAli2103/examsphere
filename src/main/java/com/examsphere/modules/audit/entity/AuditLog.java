package com.examsphere.modules.audit.entity;

import com.examsphere.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_occurred_at", columnList = "occurred_at"),
        @Index(name = "idx_audit_actor", columnList = "actor_username")
})
public class AuditLog extends AuditableEntity {

    @Column(name = "actor_username", nullable = false, length = 80)
    private String actorUsername;

    @Column(name = "action", nullable = false, length = 80)
    private String action;

    @Column(name = "target_entity", nullable = false, length = 80)
    private String targetEntity;

    @Column(name = "target_id", length = 64)
    private String targetId;

    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @Column(name = "source_ip", length = 64)
    private String sourceIp;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditLog() {
    }

    public AuditLog(String actorUsername,
                    String action,
                    String targetEntity,
                    String targetId,
                    String summary,
                    String sourceIp) {
        this.actorUsername = actorUsername;
        this.action = action;
        this.targetEntity = targetEntity;
        this.targetId = targetId;
        this.summary = summary;
        this.sourceIp = sourceIp;
        this.occurredAt = Instant.now();
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public String getAction() {
        return action;
    }

    public String getTargetEntity() {
        return targetEntity;
    }

    public String getTargetId() {
        return targetId;
    }

    public String getSummary() {
        return summary;
    }

    public String getSourceIp() {
        return sourceIp;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
