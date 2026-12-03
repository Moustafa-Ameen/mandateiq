package com.example.portfolio.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
public class AuditLog {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "action_type", nullable = false)
    private String actionType;

    @Column(name = "advisor_id", nullable = false)
    private UUID advisorId;

    @Column(name = "client_id")
    private UUID clientId;

    @Column(nullable = false)
    private Instant timestamp = Instant.now();

    @Column(nullable = false, length = 1000)
    private String summary;

    protected AuditLog() {
    }

    public AuditLog(String actionType, UUID advisorId, UUID clientId, String summary) {
        this.actionType = actionType;
        this.advisorId = advisorId;
        this.clientId = clientId;
        this.summary = summary;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAdvisorId() {
        return advisorId;
    }

    public UUID getClientId() {
        return clientId;
    }

    public String getSummary() {
        return summary;
    }

    public String getActionType() {
        return actionType;
    }

    public Instant getTimestamp() {
        return timestamp;
    }
}
