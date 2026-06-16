package com.example.portfolio.allocation;

import com.example.portfolio.common.AssetClass;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.List;

public final class AllocationDtos {
    private AllocationDtos() {
    }

    public record AllocationSliceRequest(
            @NotNull AssetClass assetClass,
            @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal percentage
    ) {
    }

    public record TargetAllocationRequest(
            @NotEmpty List<@Valid AllocationSliceRequest> allocations
    ) {
    }

    public record AllocationSliceResponse(
            AssetClass assetClass,
            BigDecimal percentage
    ) {
        public static AllocationSliceResponse from(TargetAllocation allocation) {
            return new AllocationSliceResponse(allocation.getAssetClass(), allocation.getPercentage());
        }
    }

    public record TargetAllocationResponse(
            List<AllocationSliceResponse> allocations,
            List<String> suitabilityNotes
    ) {
    }
}
