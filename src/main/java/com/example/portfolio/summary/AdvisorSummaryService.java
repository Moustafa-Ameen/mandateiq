package com.example.portfolio.summary;

import com.example.portfolio.allocation.AllocationSuitabilityService;
import com.example.portfolio.audit.AuditLog;
import com.example.portfolio.audit.AuditLogRepository;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientRepository;
import com.example.portfolio.common.AssetClass;
import com.example.portfolio.allocation.TargetAllocationRepository;
import com.example.portfolio.drift.DriftCalculator;
import com.example.portfolio.drift.DriftService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Book-level metrics for the advisor dashboard header. Read-only and deliberately not audited,
 * so viewing the summary does not change the "last activity" it reports.
 */
@Service
public class AdvisorSummaryService {
    private final ClientRepository clientRepository;
    private final TargetAllocationRepository targetAllocationRepository;
    private final AuditLogRepository auditLogRepository;
    private final DriftService driftService;
    private final DriftCalculator driftCalculator;
    private final AllocationSuitabilityService suitabilityService;

    public AdvisorSummaryService(
            ClientRepository clientRepository,
            TargetAllocationRepository targetAllocationRepository,
            AuditLogRepository auditLogRepository,
            DriftService driftService,
            DriftCalculator driftCalculator,
            AllocationSuitabilityService suitabilityService
    ) {
        this.clientRepository = clientRepository;
        this.targetAllocationRepository = targetAllocationRepository;
        this.auditLogRepository = auditLogRepository;
        this.driftService = driftService;
        this.driftCalculator = driftCalculator;
        this.suitabilityService = suitabilityService;
    }

    @Transactional(readOnly = true)
    public AdvisorSummary summarize(UUID advisorId) {
        List<ClientProfile> clients = clientRepository.findByAdvisorIdOrderByCreatedAtDesc(advisorId);
        BigDecimal threshold = DriftService.DEFAULT_THRESHOLD;
        BigDecimal aum = BigDecimal.ZERO;
        int funded = 0;
        int outsideBand = 0;
        int unsuitable = 0;
        int withoutTarget = 0;

        for (ClientProfile client : clients) {
            DriftService.PortfolioSnapshot snapshot = driftService.portfolioSnapshot(client.getId());
            boolean isFunded = snapshot.totalPortfolioValue().compareTo(BigDecimal.ZERO) > 0;
            aum = aum.add(snapshot.totalPortfolioValue());
            if (isFunded) {
                funded++;
            }

            Map<AssetClass, BigDecimal> target = new EnumMap<>(AssetClass.class);
            targetAllocationRepository.findByClientId(client.getId())
                    .forEach(slice -> target.put(slice.getAssetClass(), slice.getPercentage()));
            if (target.isEmpty()) {
                withoutTarget++;
                continue;
            }
            if (!suitabilityService.isSuitable(client.getRiskCategory(), target)) {
                unsuitable++;
            }
            // An unfunded portfolio is "100% off target" by definition; only count real drift.
            if (isFunded && driftCalculator.calculate(
                    snapshot.totalPortfolioValue(), target, snapshot.currentPercentages(), threshold
            ).portfolioOutsideThreshold()) {
                outsideBand++;
            }
        }

        Optional<AuditLog> lastActivity = auditLogRepository.findFirstByAdvisorIdOrderByTimestampDesc(advisorId);
        return new AdvisorSummary(
                aum.setScale(2, RoundingMode.HALF_UP),
                clients.size(),
                funded,
                outsideBand,
                unsuitable,
                withoutTarget,
                threshold,
                lastActivity.map(AuditLog::getTimestamp).orElse(null),
                lastActivity.map(AuditLog::getActionType).orElse(null)
        );
    }
}
