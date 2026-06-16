package com.example.portfolio.risk;

import com.example.portfolio.clients.ClientDtos.ClientRequest;
import com.example.portfolio.clients.IncomeStability;
import com.example.portfolio.clients.InvestmentHorizon;
import com.example.portfolio.clients.InvestmentObjective;
import com.example.portfolio.clients.LiquidityNeeds;
import com.example.portfolio.clients.RiskTolerance;
import com.example.portfolio.common.RiskCategory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiskScoringServiceTest {
    private final RiskScoringService service = new RiskScoringService();

    @Test
    void mapsDefensiveQuestionnaireToConservative() {
        RiskAssessment assessment = service.assess(new ClientRequest(
                "Client",
                "client@example.com",
                "UAE",
                70,
                InvestmentHorizon.SHORT,
                LiquidityNeeds.HIGH,
                IncomeStability.LOW,
                RiskTolerance.LOW,
                InvestmentObjective.CAPITAL_PRESERVATION
        ));

        assertThat(assessment.score()).isEqualTo(6);
        assertThat(assessment.category()).isEqualTo(RiskCategory.CONSERVATIVE);
    }

    @Test
    void mapsGrowthQuestionnaireToAggressive() {
        RiskAssessment assessment = service.assess(new ClientRequest(
                "Client",
                "client@example.com",
                "UAE",
                30,
                InvestmentHorizon.LONG,
                LiquidityNeeds.LOW,
                IncomeStability.HIGH,
                RiskTolerance.VERY_HIGH,
                InvestmentObjective.SPECULATION
        ));

        assertThat(assessment.score()).isEqualTo(30);
        assertThat(assessment.category()).isEqualTo(RiskCategory.AGGRESSIVE);
    }
}
