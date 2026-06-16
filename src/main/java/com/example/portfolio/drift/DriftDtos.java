package com.example.portfolio.drift;

import com.example.portfolio.common.AssetClass;

import java.math.BigDecimal;
import java.util.List;

public final class DriftDtos {
    private DriftDtos() {
    }

    public record DriftLine(
            AssetClass assetClass,
            BigDecimal targetPercentage,
            BigDecimal currentPercentage,
            BigDecimal driftPercentage,
            boolean outsideThreshold
    ) {
    }

    public record DriftReport(
            BigDecimal totalPortfolioValue,
            BigDecimal thresholdPercentage,
            boolean portfolioOutsideThreshold,
            List<DriftLine> lines
    ) {
    }
}
