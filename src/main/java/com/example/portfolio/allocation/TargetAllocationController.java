package com.example.portfolio.allocation;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static com.example.portfolio.allocation.AllocationDtos.TargetAllocationRequest;
import static com.example.portfolio.allocation.AllocationDtos.TargetAllocationResponse;

@RestController
@RequestMapping("/api/v1/clients/{clientId}/target-allocation")
public class TargetAllocationController {
    private final TargetAllocationService targetAllocationService;

    public TargetAllocationController(TargetAllocationService targetAllocationService) {
        this.targetAllocationService = targetAllocationService;
    }

    @PutMapping
    @Operation(summary = "Create or replace a client's target allocation")
    TargetAllocationResponse replace(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @Valid @RequestBody TargetAllocationRequest request
    ) {
        return targetAllocationService.replace(advisor.id(), clientId, request);
    }

    @PostMapping("/check")
    @Operation(summary = "Check a proposed target allocation against the client's risk category without saving it")
    TargetAllocationResponse check(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @Valid @RequestBody TargetAllocationRequest request
    ) {
        return targetAllocationService.check(advisor.id(), clientId, request);
    }

    @GetMapping
    @Operation(summary = "View a client's target allocation")
    TargetAllocationResponse get(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return targetAllocationService.get(advisor.id(), clientId);
    }
}
