package com.example.portfolio.drift;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.UUID;

import static com.example.portfolio.drift.DriftDtos.DriftReport;

@RestController
@RequestMapping("/api/v1/clients/{clientId}/drift")
public class DriftController {
    private final DriftService driftService;

    public DriftController(DriftService driftService) {
        this.driftService = driftService;
    }

    @GetMapping
    @Operation(summary = "Generate a portfolio drift report")
    DriftReport report(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @RequestParam(required = false) BigDecimal threshold
    ) {
        return driftService.report(advisor.id(), clientId, threshold);
    }
}
