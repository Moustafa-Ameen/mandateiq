package com.example.portfolio.allocation;

import com.example.portfolio.common.AssetClass;
import com.example.portfolio.common.RiskCategory;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AllocationSuitabilityServiceTest {
    private final AllocationSuitabilityService service = new AllocationSuitabilityService();

    @Test
    void flagsEquityHeavyTargetForConservativeClient() {
        Map<AssetClass, BigDecimal> allocation = Map.of(
                AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(55),
                AssetClass.GCC_EQUITY, BigDecimal.valueOf(15),
                AssetClass.BONDS, BigDecimal.valueOf(20),
                AssetClass.CASH, BigDecimal.valueOf(10)
        );

        assertThat(service.validate(RiskCategory.CONSERVATIVE, allocation))
                .anySatisfy(note -> assertThat(note).contains("equity"));
    }

    @Test
    void acceptsBalancedTargetForBalancedClient() {
        Map<AssetClass, BigDecimal> allocation = Map.of(
                AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(45),
                AssetClass.GCC_EQUITY, BigDecimal.valueOf(10),
                AssetClass.BONDS, BigDecimal.valueOf(30),
                AssetClass.CASH, BigDecimal.valueOf(10),
                AssetClass.ALTERNATIVES, BigDecimal.valueOf(5)
        );

        assertThat(service.validate(RiskCategory.BALANCED, allocation)).isEmpty();
    }
}
