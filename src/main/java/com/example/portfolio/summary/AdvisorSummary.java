package com.example.portfolio.summary;

import java.math.BigDecimal;
import java.time.Instant;

public record AdvisorSummary(
        BigDecimal totalAssetsUnderManagement,
        int clientCount,
        int fundedClientCount,
        int clientsOutsideDriftBand,
        int clientsWithUnsuitableTarget,
        int clientsWithoutTarget,
        BigDecimal driftThresholdPercentage,
        Instant lastActivityAt,
        String lastActivityType
) {
}
