package com.example.portfolio.recommendations;

import com.example.portfolio.audit.AuditService;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.InvestmentHorizon;
import com.example.portfolio.clients.LiquidityNeeds;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.common.AssetClass;
import com.example.portfolio.common.RiskCategory;
import com.example.portfolio.drift.DriftService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.example.portfolio.recommendations.RebalanceDtos.RebalanceAdjustment;
import static com.example.portfolio.recommendations.RebalanceDtos.RebalanceRecommendation;
import static com.example.portfolio.recommendations.RebalanceDtos.RecommendationAction;

@Service
public class RebalanceRecommendationService {
    private static final BigDecimal MIN_ACTION_AMOUNT = BigDecimal.valueOf(1);

    private final ClientService clientService;
    private final DriftService driftService;
    private final AuditService auditService;

    public RebalanceRecommendationService(ClientService clientService, DriftService driftService, AuditService auditService) {
        this.clientService = clientService;
        this.driftService = driftService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public RebalanceRecommendation recommend(UUID advisorId, UUID clientId) {
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        DriftService.PortfolioSnapshot snapshot = driftService.portfolioSnapshot(clientId);
        Map<AssetClass, BigDecimal> target = driftService.targetAllocationMap(clientId);
        if (target.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target allocation is not set for this client");
        }

        List<RebalanceAdjustment> adjustments = Arrays.stream(AssetClass.values())
                .map(assetClass -> adjustment(client, assetClass, snapshot, target))
                .filter(adjustment -> adjustment.amount().compareTo(MIN_ACTION_AMOUNT) >= 0)
                .toList();

        List<String> portfolioWarnings = portfolioWarnings(client);
        auditService.log("RECOMMENDATION_GENERATED", advisorId, clientId,
                "Generated " + adjustments.size() + " rebalance adjustment(s)");
        return new RebalanceRecommendation(snapshot.totalPortfolioValue(), adjustments, portfolioWarnings);
    }

    private RebalanceAdjustment adjustment(
            ClientProfile client,
            AssetClass assetClass,
            DriftService.PortfolioSnapshot snapshot,
            Map<AssetClass, BigDecimal> targetPercentages
    ) {
        BigDecimal total = snapshot.totalPortfolioValue();
        BigDecimal currentValue = snapshot.valuesByAssetClass().getOrDefault(assetClass, BigDecimal.ZERO);
        BigDecimal targetPercentage = targetPercentages.getOrDefault(assetClass, BigDecimal.ZERO);
        BigDecimal targetValue = total.multiply(targetPercentage).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal difference = targetValue.subtract(currentValue).setScale(2, RoundingMode.HALF_UP);
        RecommendationAction action = difference.signum() > 0 ? RecommendationAction.BUY : RecommendationAction.SELL;
        BigDecimal amount = difference.abs();
        String explanation = explanation(action, assetClass, amount, targetPercentage);
        return new RebalanceAdjustment(
                assetClass,
                action,
                amount,
                snapshot.currentPercentages().getOrDefault(assetClass, BigDecimal.ZERO),
                targetPercentage,
                explanation,
                suitabilityWarnings(client, assetClass, action)
        );
    }

    private String explanation(RecommendationAction action, AssetClass assetClass, BigDecimal amount, BigDecimal targetPercentage) {
        return action + " " + amount + " of " + assetClass + " to move closer to the " + targetPercentage + "% target.";
    }

    private List<String> suitabilityWarnings(ClientProfile client, AssetClass assetClass, RecommendationAction action) {
        List<String> warnings = new ArrayList<>();
        boolean growthAsset = assetClass == AssetClass.GLOBAL_EQUITY
                || assetClass == AssetClass.GCC_EQUITY
                || assetClass == AssetClass.ALTERNATIVES
                || assetClass == AssetClass.REAL_ESTATE;

        if (action == RecommendationAction.BUY && growthAsset && client.getRiskCategory() == RiskCategory.CONSERVATIVE) {
            warnings.add("Buying growth assets for a conservative client requires advisor review.");
        }
        if (action == RecommendationAction.BUY && growthAsset && client.getInvestmentHorizon() == InvestmentHorizon.SHORT) {
            warnings.add("Growth-asset purchases may conflict with a short investment horizon.");
        }
        if (action == RecommendationAction.SELL && assetClass == AssetClass.CASH && client.getLiquidityNeeds() == LiquidityNeeds.HIGH) {
            warnings.add("Selling cash may conflict with high liquidity needs.");
        }
        return warnings;
    }

    private List<String> portfolioWarnings(ClientProfile client) {
        List<String> warnings = new ArrayList<>();
        if (client.getLiquidityNeeds() == LiquidityNeeds.HIGH && client.getInvestmentHorizon() == InvestmentHorizon.SHORT) {
            warnings.add("Client has high liquidity needs and a short horizon; review any growth-oriented rebalancing manually.");
        }
        return warnings;
    }
}
