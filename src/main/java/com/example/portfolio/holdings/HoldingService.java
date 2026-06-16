package com.example.portfolio.holdings;

import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.AssetClass;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.example.portfolio.holdings.HoldingDtos.AssetClassAllocation;
import static com.example.portfolio.holdings.HoldingDtos.CurrentAllocationResponse;
import static com.example.portfolio.holdings.HoldingDtos.HoldingRequest;
import static com.example.portfolio.holdings.HoldingDtos.HoldingResponse;

@Service
public class HoldingService {
    private final HoldingRepository holdingRepository;
    private final ClientService clientService;

    public HoldingService(HoldingRepository holdingRepository, ClientService clientService) {
        this.holdingRepository = holdingRepository;
        this.clientService = clientService;
    }

    @Transactional
    public HoldingResponse add(UUID advisorId, UUID clientId, HoldingRequest request) {
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        Holding saved = holdingRepository.save(new Holding(
                client,
                request.symbol(),
                request.name(),
                request.assetClass(),
                request.marketValue().setScale(2, RoundingMode.HALF_UP),
                request.currency()
        ));
        return HoldingResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<HoldingResponse> list(UUID advisorId, UUID clientId) {
        clientService.getOwnedClient(advisorId, clientId);
        return holdingRepository.findByClientId(clientId).stream()
                .map(HoldingResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CurrentAllocationResponse currentAllocation(UUID advisorId, UUID clientId) {
        clientService.getOwnedClient(advisorId, clientId);
        return calculateCurrentAllocation(holdingRepository.findByClientId(clientId));
    }

    public CurrentAllocationResponse calculateCurrentAllocation(List<Holding> holdings) {
        Map<AssetClass, BigDecimal> byAsset = new EnumMap<>(AssetClass.class);
        for (Holding holding : holdings) {
            byAsset.merge(holding.getAssetClass(), holding.getMarketValue(), BigDecimal::add);
        }
        BigDecimal total = byAsset.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        List<AssetClassAllocation> allocations = byAsset.entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().name()))
                .map(entry -> new AssetClassAllocation(
                        entry.getKey(),
                        entry.getValue().setScale(2, RoundingMode.HALF_UP),
                        percentage(entry.getValue(), total)
                ))
                .toList();
        return new CurrentAllocationResponse(total, allocations);
    }

    private BigDecimal percentage(BigDecimal value, BigDecimal total) {
        if (total.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return value.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }
}
