package com.example.portfolio.drift;

import com.example.portfolio.common.AssetClass;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static com.example.portfolio.drift.DriftDtos.DriftLine;
import static com.example.portfolio.drift.DriftDtos.DriftReport;

@Component
public class DriftCalculator {
    public DriftReport calculate(
            BigDecimal totalPortfolioValue,
            Map<AssetClass, BigDecimal> targetPercentages,
            Map<AssetClass, BigDecimal> currentPercentages,
            BigDecimal thresholdPercentage
    ) {
        Map<AssetClass, BigDecimal> normalizedTargets = new EnumMap<>(AssetClass.class);
        normalizedTargets.putAll(targetPercentages);
        Map<AssetClass, BigDecimal> normalizedCurrent = new EnumMap<>(AssetClass.class);
        normalizedCurrent.putAll(currentPercentages);

        List<DriftLine> lines = Arrays.stream(AssetClass.values())
                .sorted(Comparator.comparing(Enum::name))
                .map(assetClass -> line(assetClass, normalizedTargets, normalizedCurrent, thresholdPercentage))
                .toList();
        boolean outside = lines.stream().anyMatch(DriftLine::outsideThreshold);
        return new DriftReport(
                totalPortfolioValue.setScale(2, RoundingMode.HALF_UP),
                thresholdPercentage.setScale(2, RoundingMode.HALF_UP),
                outside,
                lines
        );
    }

    private DriftLine line(
            AssetClass assetClass,
            Map<AssetClass, BigDecimal> targetPercentages,
            Map<AssetClass, BigDecimal> currentPercentages,
            BigDecimal threshold
    ) {
        BigDecimal target = value(targetPercentages, assetClass);
        BigDecimal current = value(currentPercentages, assetClass);
        BigDecimal drift = current.subtract(target).setScale(2, RoundingMode.HALF_UP);
        return new DriftLine(
                assetClass,
                target,
                current,
                drift,
                drift.abs().compareTo(threshold) > 0
        );
    }

    private BigDecimal value(Map<AssetClass, BigDecimal> percentages, AssetClass assetClass) {
        return percentages.getOrDefault(assetClass, BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
