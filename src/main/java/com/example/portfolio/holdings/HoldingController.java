package com.example.portfolio.holdings;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

import static com.example.portfolio.holdings.HoldingDtos.CurrentAllocationResponse;
import static com.example.portfolio.holdings.HoldingDtos.HoldingRequest;
import static com.example.portfolio.holdings.HoldingDtos.HoldingResponse;

@RestController
@RequestMapping("/api/v1/clients/{clientId}/holdings")
public class HoldingController {
    private final HoldingService holdingService;

    public HoldingController(HoldingService holdingService) {
        this.holdingService = holdingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a holding for a client")
    HoldingResponse add(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @Valid @RequestBody HoldingRequest request
    ) {
        return holdingService.add(advisor.id(), clientId, request);
    }

    @GetMapping
    @Operation(summary = "List client holdings")
    List<HoldingResponse> list(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return holdingService.list(advisor.id(), clientId);
    }

    @GetMapping("/allocation")
    @Operation(summary = "Calculate current allocation by asset class")
    CurrentAllocationResponse currentAllocation(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return holdingService.currentAllocation(advisor.id(), clientId);
    }
}
