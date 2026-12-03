package com.examsphere.modules.examsecurity.entity;

import com.examsphere.common.entity.AuditableEntity;
import com.examsphere.modules.examsecurity.enums.SecurityEventType;
import com.examsphere.modules.examsecurity.enums.SeverityLevel;
import com.examsphere.modules.execution.entity.ExamAttempt;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "security_events")
public class SecurityEvent extends AuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "attempt_id", nullable = false)
    private ExamAttempt attempt;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private SecurityEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private SeverityLevel severity;

    @Column(name = "weight_applied", nullable = false)
    private int weightApplied;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "client_timestamp", length = 64)
    private String clientTimestamp;

    @Column(name = "observed_ip", length = 64)
    private String observedIp;

    @Column(name = "details", length = 500)
    private String details;

    protected SecurityEvent() {
    }

    public SecurityEvent(ExamAttempt attempt,
                         SecurityEventType eventType,
                         SeverityLevel severity,
                         int weightApplied,
                         Instant occurredAt,
                         String clientTimestamp,
                         String observedIp,
                         String details) {
        this.attempt = attempt;
        this.eventType = eventType;
        this.severity = severity;
        this.weightApplied = weightApplied;
        this.occurredAt = occurredAt;
        this.clientTimestamp = clientTimestamp;
        this.observedIp = observedIp;
        this.details = details;
    }

    public ExamAttempt getAttempt() { return attempt; }
    public SecurityEventType getEventType() { return eventType; }
    public SeverityLevel getSeverity() { return severity; }
    public int getWeightApplied() { return weightApplied; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getClientTimestamp() { return clientTimestamp; }
    public String getObservedIp() { return observedIp; }
    public String getDetails() { return details; }
}
