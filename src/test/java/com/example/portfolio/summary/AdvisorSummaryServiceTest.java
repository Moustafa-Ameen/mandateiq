package com.example.portfolio.summary;

import com.example.portfolio.allocation.AllocationSuitabilityService;
import com.example.portfolio.allocation.TargetAllocation;
import com.example.portfolio.allocation.TargetAllocationRepository;
import com.example.portfolio.audit.AuditLog;
import com.example.portfolio.audit.AuditLogRepository;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientRepository;
import com.example.portfolio.common.AssetClass;
import com.example.portfolio.common.RiskCategory;
import com.example.portfolio.drift.DriftCalculator;
import com.example.portfolio.drift.DriftService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdvisorSummaryServiceTest {
    private final ClientRepository clientRepository = mock(ClientRepository.class);
    private final TargetAllocationRepository targetRepository = mock(TargetAllocationRepository.class);
    private final AuditLogRepository auditLogRepository = mock(AuditLogRepository.class);
    private final DriftService driftService = mock(DriftService.class);
    private final AdvisorSummaryService service = new AdvisorSummaryService(
            clientRepository, targetRepository, auditLogRepository, driftService,
            new DriftCalculator(), new AllocationSuitabilityService());

    @Test
    void summarizesBookAcrossClients() {
        UUID advisorId = UUID.randomUUID();
        Map<AssetClass, Integer> aggressiveModel = Map.of(
                AssetClass.GLOBAL_EQUITY, 45, AssetClass.GCC_EQUITY, 15, AssetClass.BONDS, 20,
                AssetClass.CASH, 10, AssetClass.ALTERNATIVES, 5, AssetClass.REAL_ESTATE, 5);

        // On target and suitable.
        ClientProfile inBand = client(RiskCategory.AGGRESSIVE, 100_000, aggressiveModel, aggressiveModel);
        // Equity-heavy target is unsuitable for a conservative client, and an all-cash portfolio has drifted.
        ClientProfile drifted = client(RiskCategory.CONSERVATIVE, 50_000,
                Map.of(AssetClass.GLOBAL_EQUITY, 80, AssetClass.BONDS, 20),
                Map.of(AssetClass.CASH, 100));
        // New client: no target, no holdings.
        ClientProfile fresh = client(RiskCategory.BALANCED, 0, Map.of(), Map.of());

        when(clientRepository.findByAdvisorIdOrderByCreatedAtDesc(advisorId)).thenReturn(List.of(inBand, drifted, fresh));
        AuditLog lastLog = new AuditLog("TARGET_ALLOCATION_CHANGED", advisorId, null, "changed");
        when(auditLogRepository.findFirstByAdvisorIdOrderByTimestampDesc(advisorId)).thenReturn(Optional.of(lastLog));

        AdvisorSummary summary = service.summarize(advisorId);

        assertThat(summary.totalAssetsUnderManagement()).isEqualByComparingTo("150000");
        assertThat(summary.clientCount()).isEqualTo(3);
        assertThat(summary.fundedClientCount()).isEqualTo(2);
        assertThat(summary.clientsOutsideDriftBand()).isEqualTo(1);
        assertThat(summary.clientsWithUnsuitableTarget()).isEqualTo(1);
        assertThat(summary.clientsWithoutTarget()).isEqualTo(1);
        assertThat(summary.lastActivityType()).isEqualTo("TARGET_ALLOCATION_CHANGED");
        assertThat(summary.lastActivityAt()).isEqualTo(lastLog.getTimestamp());
    }

    @Test
    void emptyBookHasZeroesAndNoActivity() {
        UUID advisorId = UUID.randomUUID();
        when(clientRepository.findByAdvisorIdOrderByCreatedAtDesc(advisorId)).thenReturn(List.of());
        when(auditLogRepository.findFirstByAdvisorIdOrderByTimestampDesc(advisorId)).thenReturn(Optional.empty());

        AdvisorSummary summary = service.summarize(advisorId);

        assertThat(summary.totalAssetsUnderManagement()).isEqualByComparingTo("0");
        assertThat(summary.clientCount()).isZero();
        assertThat(summary.lastActivityAt()).isNull();
    }

    private ClientProfile client(RiskCategory category, int total, Map<AssetClass, Integer> target, Map<AssetClass, Integer> current) {
        UUID id = UUID.randomUUID();
        ClientProfile client = mock(ClientProfile.class);
        when(client.getId()).thenReturn(id);
        when(client.getRiskCategory()).thenReturn(category);
        when(targetRepository.findByClientId(id)).thenReturn(target.entrySet().stream()
                .map(entry -> new TargetAllocation(client, entry.getKey(), BigDecimal.valueOf(entry.getValue())))
                .toList());
        Map<AssetClass, BigDecimal> percentages = new EnumMap<>(AssetClass.class);
        for (AssetClass assetClass : AssetClass.values()) {
            percentages.put(assetClass, BigDecimal.valueOf(current.getOrDefault(assetClass, 0)));
        }
        when(driftService.portfolioSnapshot(id))
                .thenReturn(new DriftService.PortfolioSnapshot(BigDecimal.valueOf(total), Map.of(), percentages));
        return client;
    }
}
