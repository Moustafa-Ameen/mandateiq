package com.example.portfolio.allocation;

import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.common.AssetClass;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "target_allocations", uniqueConstraints = {
        @UniqueConstraint(name = "uk_target_allocation_client_asset", columnNames = {"client_id", "asset_class"})
})
public class TargetAllocation {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_class", nullable = false)
    private AssetClass assetClass;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal percentage;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected TargetAllocation() {
    }

    public TargetAllocation(ClientProfile client, AssetClass assetClass, BigDecimal percentage) {
        this.client = client;
        this.assetClass = assetClass;
        this.percentage = percentage;
    }

    public UUID getId() {
        return id;
    }

    public ClientProfile getClient() {
        return client;
    }

    public AssetClass getAssetClass() {
        return assetClass;
    }

    public BigDecimal getPercentage() {
        return percentage;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
