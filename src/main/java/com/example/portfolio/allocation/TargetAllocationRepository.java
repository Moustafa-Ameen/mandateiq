package com.example.portfolio.allocation;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface TargetAllocationRepository extends JpaRepository<TargetAllocation, UUID> {
    List<TargetAllocation> findByClientId(UUID clientId);

    // Bulk delete runs immediately, so replacement rows can be inserted in the same transaction
    // without tripping the (client_id, asset_class) unique constraint.
    @Modifying(flushAutomatically = true)
    @Query("delete from TargetAllocation t where t.client.id = :clientId")
    void deleteByClientId(@Param("clientId") UUID clientId);
}
