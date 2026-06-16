package com.example.portfolio.drift;

import com.example.portfolio.common.AssetClass;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DriftCalculatorTest {
    private final DriftCalculator calculator = new DriftCalculator();

    @Test
    void flagsAssetClassesOutsideThreshold() {
        DriftDtos.DriftReport report = calculator.calculate(
                BigDecimal.valueOf(100000),
                Map.of(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(60), AssetClass.BONDS, BigDecimal.valueOf(40)),
                Map.of(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(72), AssetClass.BONDS, BigDecimal.valueOf(28)),
                BigDecimal.valueOf(5)
        );

        assertThat(report.portfolioOutsideThreshold()).isTrue();
        assertThat(report.lines())
                .filteredOn(line -> line.assetClass() == AssetClass.GLOBAL_EQUITY)
                .singleElement()
                .satisfies(line -> {
                    assertThat(line.driftPercentage()).isEqualByComparingTo("12.00");
                    assertThat(line.outsideThreshold()).isTrue();
                });
    }
}
