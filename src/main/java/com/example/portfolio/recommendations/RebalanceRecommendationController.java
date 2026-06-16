package com.example.portfolio.recommendations;

import com.example.portfolio.auth.AdvisorPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static com.example.portfolio.recommendations.RebalanceDtos.RebalanceRecommendation;

@RestController
@RequestMapping("/api/v1/clients/{clientId}/recommendations")
public class RebalanceRecommendationController {
    private final RebalanceRecommendationService recommendationService;

    public RebalanceRecommendationController(RebalanceRecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/rebalance")
    @Operation(summary = "Generate rebalancing recommendations")
    RebalanceRecommendation recommend(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return recommendationService.recommend(advisor.id(), clientId);
    }
}
