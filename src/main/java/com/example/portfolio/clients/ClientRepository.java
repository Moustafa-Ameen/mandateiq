package com.example.portfolio.clients;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClientRepository extends JpaRepository<ClientProfile, UUID> {
    List<ClientProfile> findByAdvisorIdOrderByCreatedAtDesc(UUID advisorId);

    Optional<ClientProfile> findByIdAndAdvisorId(UUID id, UUID advisorId);
}
