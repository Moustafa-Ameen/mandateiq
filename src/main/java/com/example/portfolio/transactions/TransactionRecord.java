package com.example.portfolio.transactions;

import com.example.portfolio.auth.Advisor;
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
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Immutable
@Table(name = "transactions")
public class TransactionRecord {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private ClientProfile client;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(name = "asset_class")
    private AssetClass assetClass;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(length = 1000)
    private String description;

    @Column(name = "reversal_of")
    private UUID reversalOf;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private Advisor createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected TransactionRecord() {
    }

    public TransactionRecord(
            ClientProfile client,
            TransactionType type,
            String symbol,
            AssetClass assetClass,
            BigDecimal amount,
            String currency,
            String description,
            UUID reversalOf,
            Advisor createdBy
    ) {
        this.client = client;
        this.type = type;
        this.symbol = symbol == null ? null : symbol.toUpperCase();
        this.assetClass = assetClass;
        this.amount = amount;
        this.currency = currency.toUpperCase();
        this.description = description;
        this.reversalOf = reversalOf;
        this.createdBy = createdBy;
    }

    public UUID getId() {
        return id;
    }

    public ClientProfile getClient() {
        return client;
    }

    public TransactionType getType() {
        return type;
    }

    public String getSymbol() {
        return symbol;
    }

    public AssetClass getAssetClass() {
        return assetClass;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getDescription() {
        return description;
    }

    public UUID getReversalOf() {
        return reversalOf;
    }

    public Advisor getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
