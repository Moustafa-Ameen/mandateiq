package com.example.portfolio.allocation;

import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.common.RiskCategory;
import com.example.portfolio.common.AssetClass;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.example.portfolio.allocation.AllocationDtos.AllocationSliceRequest;
import static com.example.portfolio.allocation.AllocationDtos.TargetAllocationRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TargetAllocationServiceTest {
    private final TargetAllocationService service = new TargetAllocationService(null, null, null, null);

    @Test
    void rejectsAllocationsThatDoNotTotalOneHundredPercent() {
        TargetAllocationRequest request = new TargetAllocationRequest(List.of(
                new AllocationSliceRequest(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(60)),
                new AllocationSliceRequest(AssetClass.BONDS, BigDecimal.valueOf(30))
        ));

        assertThatThrownBy(() -> service.normalizeAndValidate(request))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("must total 100.00");
    }

    @Test
    void acceptsAndNormalizesValidAllocations() {
        TargetAllocationRequest request = new TargetAllocationRequest(List.of(
                new AllocationSliceRequest(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(60)),
                new AllocationSliceRequest(AssetClass.BONDS, BigDecimal.valueOf(40))
        ));

        Map<AssetClass, BigDecimal> allocation = service.normalizeAndValidate(request);

        assertThat(allocation).containsEntry(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(60).setScale(2));
        assertThat(allocation).containsEntry(AssetClass.BONDS, BigDecimal.valueOf(40).setScale(2));
    }

    @Test
    void checkReturnsSuitabilityNotesWithoutSaving() {
        UUID advisorId = UUID.randomUUID();
        UUID clientId = UUID.randomUUID();
        ClientService clientService = mock(ClientService.class);
        ClientProfile client = mock(ClientProfile.class);
        TargetAllocationRepository repository = mock(TargetAllocationRepository.class);
        when(client.getRiskCategory()).thenReturn(RiskCategory.CONSERVATIVE);
        when(clientService.getOwnedClient(advisorId, clientId)).thenReturn(client);
        TargetAllocationService checkingService =
                new TargetAllocationService(repository, clientService, new AllocationSuitabilityService(), null);

        var response = checkingService.check(advisorId, clientId, new TargetAllocationRequest(List.of(
                new AllocationSliceRequest(AssetClass.GLOBAL_EQUITY, BigDecimal.valueOf(80)),
                new AllocationSliceRequest(AssetClass.BONDS, BigDecimal.valueOf(20))
        )));

        assertThat(response.suitabilityNotes()).isNotEmpty();
        assertThat(response.allocations()).hasSize(2);
        verifyNoInteractions(repository);
    }
}
