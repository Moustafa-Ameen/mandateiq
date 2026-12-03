package com.example.portfolio.allocation;

import com.example.portfolio.audit.AuditService;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.common.AssetClass;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.example.portfolio.allocation.AllocationDtos.AllocationSliceResponse;
import static com.example.portfolio.allocation.AllocationDtos.TargetAllocationRequest;
import static com.example.portfolio.allocation.AllocationDtos.TargetAllocationResponse;

@Service
public class TargetAllocationService {
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100).setScale(2, RoundingMode.HALF_UP);

    private final TargetAllocationRepository targetAllocationRepository;
    private final ClientService clientService;
    private final AllocationSuitabilityService suitabilityService;
    private final AuditService auditService;

    public TargetAllocationService(
            TargetAllocationRepository targetAllocationRepository,
            ClientService clientService,
            AllocationSuitabilityService suitabilityService,
            AuditService auditService
    ) {
        this.targetAllocationRepository = targetAllocationRepository;
        this.clientService = clientService;
        this.suitabilityService = suitabilityService;
        this.auditService = auditService;
    }

    @Transactional
    public TargetAllocationResponse replace(UUID advisorId, UUID clientId, TargetAllocationRequest request) {
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        Map<AssetClass, BigDecimal> requested = normalizeAndValidate(request);
        List<String> notes = suitabilityService.validate(client.getRiskCategory(), requested);
        if (!notes.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target allocation is unsuitable: " + String.join(" ", notes));
        }

        targetAllocationRepository.deleteByClientId(clientId);
        List<TargetAllocation> saved = targetAllocationRepository.saveAll(requested.entrySet().stream()
                .map(entry -> new TargetAllocation(client, entry.getKey(), entry.getValue()))
                .toList());
        auditService.log("TARGET_ALLOCATION_CHANGED", advisorId, clientId, "Target allocation replaced");
        return response(saved, notes);
    }

    @Transactional(readOnly = true)
    public TargetAllocationResponse check(UUID advisorId, UUID clientId, TargetAllocationRequest request) {
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        Map<AssetClass, BigDecimal> requested = normalizeAndValidate(request);
        List<String> notes = suitabilityService.validate(client.getRiskCategory(), requested);
        List<AllocationSliceResponse> slices = requested.entrySet().stream()
                .map(entry -> new AllocationSliceResponse(entry.getKey(), entry.getValue()))
                .toList();
        return new TargetAllocationResponse(slices, notes);
    }

    @Transactional(readOnly = true)
    public TargetAllocationResponse get(UUID advisorId, UUID clientId) {
        clientService.getOwnedClient(advisorId, clientId);
        return response(targetAllocationRepository.findByClientId(clientId), List.of());
    }

    @Transactional(readOnly = true)
    public Map<AssetClass, BigDecimal> getAllocationMap(UUID advisorId, UUID clientId) {
        clientService.getOwnedClient(advisorId, clientId);
        return targetAllocationRepository.findByClientId(clientId).stream()
                .collect(Collectors.toMap(TargetAllocation::getAssetClass, TargetAllocation::getPercentage));
    }

    public Map<AssetClass, BigDecimal> normalizeAndValidate(TargetAllocationRequest request) {
        Map<AssetClass, BigDecimal> allocation = request.allocations().stream()
                .collect(Collectors.toMap(
                        AllocationDtos.AllocationSliceRequest::assetClass,
                        slice -> slice.percentage().setScale(2, RoundingMode.HALF_UP),
                        BigDecimal::add,
                        () -> new EnumMap<>(AssetClass.class)
                ));

        BigDecimal total = allocation.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (total.compareTo(ONE_HUNDRED) != 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Target allocation percentages must total 100.00. Actual total: " + total);
        }
        return allocation;
    }

    private TargetAllocationResponse response(List<TargetAllocation> allocations, List<String> notes) {
        Map<AssetClass, TargetAllocation> byAssetClass = allocations.stream()
                .collect(Collectors.toMap(TargetAllocation::getAssetClass, Function.identity()));
        List<AllocationSliceResponse> ordered = Arrays.stream(AssetClass.values())
                .filter(byAssetClass::containsKey)
                .map(assetClass -> AllocationSliceResponse.from(byAssetClass.get(assetClass)))
                .toList();
        return new TargetAllocationResponse(ordered, notes);
    }
}
