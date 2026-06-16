package com.example.portfolio.allocation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TargetAllocationRepository extends JpaRepository<TargetAllocation, UUID> {
    List<TargetAllocation> findByClientId(UUID clientId);

    void deleteByClientId(UUID clientId);
}
