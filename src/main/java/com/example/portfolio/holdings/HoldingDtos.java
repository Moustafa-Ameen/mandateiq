package com.example.portfolio.holdings;

import com.example.portfolio.common.AssetClass;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class HoldingDtos {
    private HoldingDtos() {
    }

    public record HoldingRequest(
            @NotBlank String symbol,
            @NotBlank String name,
            @NotNull AssetClass assetClass,
            @NotNull @DecimalMin(value = "0.00", inclusive = false) BigDecimal marketValue,
            @NotBlank @Size(min = 3, max = 3) String currency
    ) {
    }

    public record HoldingResponse(
            UUID id,
            String symbol,
            String name,
            AssetClass assetClass,
            BigDecimal marketValue,
            String currency
    ) {
        public static HoldingResponse from(Holding holding) {
            return new HoldingResponse(
                    holding.getId(),
                    holding.getSymbol(),
                    holding.getName(),
                    holding.getAssetClass(),
                    holding.getMarketValue(),
                    holding.getCurrency()
            );
        }
    }

    public record CurrentAllocationResponse(
            BigDecimal totalPortfolioValue,
            List<AssetClassAllocation> allocations
    ) {
    }

    public record AssetClassAllocation(
            AssetClass assetClass,
            BigDecimal marketValue,
            BigDecimal percentage
    ) {
    }
}
