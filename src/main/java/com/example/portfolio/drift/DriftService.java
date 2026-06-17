package com.example.portfolio.drift;

import com.example.portfolio.allocation.TargetAllocationRepository;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.common.AssetClass;
import com.example.portfolio.holdings.Holding;
import com.example.portfolio.holdings.HoldingRepository;
import com.example.portfolio.audit.AuditService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static com.example.portfolio.drift.DriftDtos.DriftReport;

@Service
public class DriftService {
    public static final BigDecimal DEFAULT_THRESHOLD = BigDecimal.valueOf(5);

    private final ClientService clientService;
    private final HoldingRepository holdingRepository;
    private final TargetAllocationRepository targetAllocationRepository;
    private final DriftCalculator driftCalculator;
    private final AuditService auditService;

    public DriftService(
            ClientService clientService,
            HoldingRepository holdingRepository,
            TargetAllocationRepository targetAllocationRepository,
            DriftCalculator driftCalculator,
            AuditService auditService
    ) {
        this.clientService = clientService;
        this.holdingRepository = holdingRepository;
        this.targetAllocationRepository = targetAllocationRepository;
        this.driftCalculator = driftCalculator;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public DriftReport report(UUID advisorId, UUID clientId, BigDecimal threshold) {
        clientService.getOwnedClient(advisorId, clientId);
        BigDecimal effectiveThreshold = threshold == null ? DEFAULT_THRESHOLD : threshold;
        Map<AssetClass, BigDecimal> target = targetAllocationMap(clientId);
        PortfolioSnapshot snapshot = portfolioSnapshot(clientId);
        DriftReport report = driftCalculator.calculate(
                snapshot.totalPortfolioValue(),
                target,
                snapshot.currentPercentages(),
                effectiveThreshold
        );
        auditService.log("DRIFT_REPORT_GENERATED", advisorId, clientId,
                "Generated drift report at threshold " + effectiveThreshold + "%");
        return report;
    }

    public PortfolioSnapshot portfolioSnapshot(UUID clientId) {
        Map<AssetClass, BigDecimal> values = new EnumMap<>(AssetClass.class);
        for (Holding holding : holdingRepository.findByClientId(clientId)) {
            values.merge(holding.getAssetClass(), holding.getMarketValue(), BigDecimal::add);
        }
        BigDecimal total = values.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        Map<AssetClass, BigDecimal> percentages = new EnumMap<>(AssetClass.class);
        for (AssetClass assetClass : AssetClass.values()) {
            BigDecimal value = values.getOrDefault(assetClass, BigDecimal.ZERO);
            percentages.put(assetClass, percentage(value, total));
        }
        return new PortfolioSnapshot(total, values, percentages);
    }

    public Map<AssetClass, BigDecimal> targetAllocationMap(UUID clientId) {
        Map<AssetClass, BigDecimal> target = new EnumMap<>(AssetClass.class);
        targetAllocationRepository.findByClientId(clientId)
                .forEach(allocation -> target.put(allocation.getAssetClass(), allocation.getPercentage()));
        if (target.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target allocation is not set for this client");
        }
        return target;
    }

    private BigDecimal percentage(BigDecimal value, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }

    public record PortfolioSnapshot(
            BigDecimal totalPortfolioValue,
            Map<AssetClass, BigDecimal> valuesByAssetClass,
            Map<AssetClass, BigDecimal> currentPercentages
    ) {
    }
}
