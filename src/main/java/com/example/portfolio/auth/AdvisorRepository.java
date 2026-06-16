package com.example.portfolio.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdvisorRepository extends JpaRepository<Advisor, UUID> {
    Optional<Advisor> findByEmail(String email);

    boolean existsByEmail(String email);
}
