package com.example.portfolio.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    Optional<AuditLog> findFirstByAdvisorIdOrderByTimestampDesc(UUID advisorId);
}
