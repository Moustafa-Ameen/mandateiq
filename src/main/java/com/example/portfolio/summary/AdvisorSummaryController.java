package com.example.portfolio.summary;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/advisor/summary")
public class AdvisorSummaryController {
    private final AdvisorSummaryService advisorSummaryService;

    public AdvisorSummaryController(AdvisorSummaryService advisorSummaryService) {
        this.advisorSummaryService = advisorSummaryService;
    }

    @GetMapping
    @Operation(summary = "Book-level metrics for the signed-in advisor: AUM, drift and suitability counts, last activity")
    AdvisorSummary get(@AuthenticationPrincipal AdvisorPrincipal advisor) {
        return advisorSummaryService.summarize(advisor.id());
    }
}
