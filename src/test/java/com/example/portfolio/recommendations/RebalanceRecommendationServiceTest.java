package com.example.portfolio.recommendations;

import com.example.portfolio.audit.AuditService;
import com.example.portfolio.auth.Advisor;
import com.example.portfolio.clients.ClientDtos.ClientRequest;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.clients.IncomeStability;
import com.example.portfolio.clients.InvestmentHorizon;
import com.example.portfolio.clients.InvestmentObjective;
import com.example.portfolio.clients.LiquidityNeeds;
import com.example.portfolio.clients.RiskTolerance;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.common.AssetClass;
import com.example.portfolio.drift.DriftService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static com.example.portfolio.recommendations.RebalanceDtos.RecommendationAction.BUY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RebalanceRecommendationServiceTest {
    @Mock
    private ClientService clientService;

    @Mock
    private DriftService driftService;

    @Mock
    private AuditService auditService;

    @Test
    void recommendsAdjustmentAndAddsSuitabilityWarnings() {
        UUID advisorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        ClientProfile client = conservativeShortHorizonClient();
        when(clientService.getOwnedClient(advisorId, clientId)).thenReturn(client);
        when(driftService.portfolioSnapshot(clientId)).thenReturn(new DriftService.PortfolioSnapshot(
                BigDecimal.valueOf(100000),
                Map.of(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(10000), AssetClass.CASH, BigDecimal.valueOf(90000)),
                Map.of(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(10), AssetClass.CASH, BigDecimal.valueOf(90))
        ));
        when(driftService.targetAllocationMap(clientId)).thenReturn(Map.of(
                AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(20),
                AssetClass.CASH, BigDecimal.valueOf(80)
        ));
        RebalanceRecommendationService service = new RebalanceRecommendationService(clientService, driftService, auditService);

        RebalanceDtos.RebalanceRecommendation recommendation = service.recommend(advisorId, clientId);

        assertThat(recommendation.adjustments())
                .filteredOn(adjustment -> adjustment.assetClass() == AssetClass.GLOBAL_EQUITY)
                .singleElement()
                .satisfies(adjustment -> {
                    assertThat(adjustment.action()).isEqualTo(BUY);
                    assertThat(adjustment.amount()).isEqualByComparingTo("10000.00");
                    assertThat(adjustment.suitabilityWarnings()).hasSize(2);
                });
    }

    @Test
    void rejectsRecommendationsWithoutTargetAllocation() {
        UUID advisorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        ClientProfile client = conservativeShortHorizonClient();
        when(clientService.getOwnedClient(advisorId, clientId)).thenReturn(client);
        when(driftService.portfolioSnapshot(clientId)).thenReturn(new DriftService.PortfolioSnapshot(
                BigDecimal.valueOf(100000),
                Map.of(AssetClass.CASH, BigDecimal.valueOf(100000)),
                Map.of(AssetClass.CASH, BigDecimal.valueOf(100))
        ));
        when(driftService.targetAllocationMap(clientId)).thenReturn(Map.of());
        RebalanceRecommendationService service = new RebalanceRecommendationService(clientService, driftService, auditService);

        assertThatThrownBy(() -> service.recommend(advisorId, clientId))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Target allocation is not set");
    }

    private ClientProfile conservativeShortHorizonClient() {
        ClientProfile client = new ClientProfile(new Advisor("Advisor", "advisor@example.com", "hash"));
        client.updateFrom(new ClientRequest(
                "Client",
                "client@example.com",
                "UAE",
                70,
                InvestmentHorizon.SHORT,
                LiquidityNeeds.HIGH,
                IncomeStability.LOW,
                RiskTolerance.LOW,
                InvestmentObjective.CAPITAL_PRESERVATION
        ), 6, com.example.portfolio.common.RiskCategory.CONSERVATIVE);
        return client;
    }
}
