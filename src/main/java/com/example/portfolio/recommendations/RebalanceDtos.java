package com.example.portfolio.recommendations;

import com.example.portfolio.common.AssetClass;

import java.math.BigDecimal;
import java.util.List;

public final class RebalanceDtos {
    private RebalanceDtos() {
    }

    public enum RecommendationAction {
        BUY,
        SELL,
        HOLD
    }

    public record RebalanceAdjustment(
            AssetClass assetClass,
            RecommendationAction action,
            BigDecimal amount,
            BigDecimal currentPercentage,
            BigDecimal targetPercentage,
            String explanation,
            List<String> suitabilityWarnings
    ) {
    }

    public record RebalanceRecommendation(
            BigDecimal totalPortfolioValue,
            List<RebalanceAdjustment> adjustments,
            List<String> portfolioWarnings
    ) {
    }
}
