package com.example.portfolio.allocation;

import com.example.portfolio.common.AssetClass;
import com.example.portfolio.common.RiskCategory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class AllocationSuitabilityService {
    public List<String> validate(RiskCategory category, Map<AssetClass, BigDecimal> allocation) {
        List<String> notes = new ArrayList<>();
        BigDecimal equity = value(allocation, AssetClass.GLOBAL_EQUITY).add(value(allocation, AssetClass.GCC_EQUITY));
        BigDecimal defensive = value(allocation, AssetClass.BONDS).add(value(allocation, AssetClass.CASH));
        BigDecimal alternatives = value(allocation, AssetClass.ALTERNATIVES).add(value(allocation, AssetClass.REAL_ESTATE));

        switch (category) {
            case CONSERVATIVE -> {
                if (equity.compareTo(BigDecimal.valueOf(40)) > 0) {
                    notes.add("Conservative clients should generally keep total equity at or below 40%.");
                }
                if (defensive.compareTo(BigDecimal.valueOf(45)) < 0) {
                    notes.add("Conservative clients should generally hold at least 45% in bonds and cash.");
                }
                if (alternatives.compareTo(BigDecimal.valueOf(15)) > 0) {
                    notes.add("Conservative clients should limit alternatives and real estate to 15%.");
                }
            }
            case BALANCED -> {
                if (equity.compareTo(BigDecimal.valueOf(70)) > 0) {
                    notes.add("Balanced clients should generally keep total equity at or below 70%.");
                }
                if (defensive.compareTo(BigDecimal.valueOf(20)) < 0) {
                    notes.add("Balanced clients should generally keep at least 20% in bonds and cash.");
                }
            }
            case GROWTH -> {
                if (equity.compareTo(BigDecimal.valueOf(45)) < 0) {
                    notes.add("Growth clients normally need at least 45% equity exposure.");
                }
                if (value(allocation, AssetClass.CASH).compareTo(BigDecimal.valueOf(25)) > 0) {
                    notes.add("Growth clients with high cash targets may be under-invested.");
                }
            }
            case AGGRESSIVE -> {
                if (equity.compareTo(BigDecimal.valueOf(60)) < 0) {
                    notes.add("Aggressive clients normally need at least 60% equity exposure.");
                }
                if (defensive.compareTo(BigDecimal.valueOf(40)) > 0) {
                    notes.add("Aggressive clients may be too defensively positioned above 40% bonds and cash.");
                }
            }
        }
        return notes;
    }

    public boolean isSuitable(RiskCategory category, Map<AssetClass, BigDecimal> allocation) {
        return validate(category, allocation).isEmpty();
    }

    private BigDecimal value(Map<AssetClass, BigDecimal> allocation, AssetClass assetClass) {
        return allocation.getOrDefault(assetClass, BigDecimal.ZERO);
    }
}
