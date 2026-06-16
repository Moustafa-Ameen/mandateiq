package com.example.portfolio.transactions;

import com.example.portfolio.common.AssetClass;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class TransactionDtos {
    private TransactionDtos() {
    }

    public record TransactionRequest(
            @NotNull TransactionType type,
            String symbol,
            AssetClass assetClass,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal amount,
            @NotBlank @Size(min = 3, max = 3) String currency,
            String description
    ) {
    }

    public record ReversalRequest(
            @NotBlank String reason
    ) {
    }

    public record TransactionResponse(
            UUID id,
            TransactionType type,
            String symbol,
            AssetClass assetClass,
            BigDecimal amount,
            String currency,
            String description,
            UUID reversalOf,
            UUID createdBy,
            Instant createdAt
    ) {
        public static TransactionResponse from(TransactionRecord transaction) {
            return new TransactionResponse(
                    transaction.getId(),
                    transaction.getType(),
                    transaction.getSymbol(),
                    transaction.getAssetClass(),
                    transaction.getAmount(),
                    transaction.getCurrency(),
                    transaction.getDescription(),
                    transaction.getReversalOf(),
                    transaction.getCreatedBy().getId(),
                    transaction.getCreatedAt()
            );
        }
    }

    public record TransactionLedgerResponse(List<TransactionResponse> transactions) {
    }
}
