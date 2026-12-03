package com.example.portfolio.transactions;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<TransactionRecord, UUID> {
    List<TransactionRecord> findByClientIdOrderByCreatedAtDesc(UUID clientId);

    Optional<TransactionRecord> findByIdAndClientId(UUID id, UUID clientId);

    boolean existsByReversalOf(UUID reversalOf);
}
