package com.example.portfolio.risk;

import com.example.portfolio.clients.ClientDtos.ClientRequest;
import com.example.portfolio.clients.IncomeStability;
import com.example.portfolio.clients.InvestmentHorizon;
import com.example.portfolio.clients.InvestmentObjective;
import com.example.portfolio.clients.LiquidityNeeds;
import com.example.portfolio.clients.RiskTolerance;
import com.example.portfolio.common.RiskCategory;
import org.springframework.stereotype.Service;

@Service
public class RiskScoringService {
    public RiskAssessment assess(ClientRequest request) {
        int score = 0;
        score += ageScore(request.age());
        score += horizonScore(request.investmentHorizon());
        score += liquidityScore(request.liquidityNeeds());
        score += incomeScore(request.incomeStability());
        score += toleranceScore(request.riskTolerance());
        score += objectiveScore(request.investmentObjective());
        return new RiskAssessment(score, category(score));
    }

    public RiskCategory category(int score) {
        if (score <= 9) {
            return RiskCategory.CONSERVATIVE;
        }
        if (score <= 14) {
            return RiskCategory.BALANCED;
        }
        if (score <= 19) {
            return RiskCategory.GROWTH;
        }
        return RiskCategory.AGGRESSIVE;
    }

    private int ageScore(int age) {
        if (age >= 65) {
            return 1;
        }
        if (age >= 50) {
            return 2;
        }
        if (age >= 35) {
            return 3;
        }
        return 4;
    }

    private int horizonScore(InvestmentHorizon horizon) {
        return switch (horizon) {
            case SHORT -> 1;
            case MEDIUM -> 3;
            case LONG -> 5;
        };
    }

    private int liquidityScore(LiquidityNeeds needs) {
        return switch (needs) {
            case HIGH -> 1;
            case MEDIUM -> 3;
            case LOW -> 5;
        };
    }

    private int incomeScore(IncomeStability stability) {
        return switch (stability) {
            case LOW -> 1;
            case MEDIUM -> 3;
            case HIGH -> 4;
        };
    }

    private int toleranceScore(RiskTolerance tolerance) {
        return switch (tolerance) {
            case LOW -> 1;
            case MEDIUM -> 3;
            case HIGH -> 5;
            case VERY_HIGH -> 6;
        };
    }

    private int objectiveScore(InvestmentObjective objective) {
        return switch (objective) {
            case CAPITAL_PRESERVATION -> 1;
            case INCOME -> 2;
            case BALANCED_GROWTH -> 3;
            case CAPITAL_GROWTH -> 5;
            case SPECULATION -> 6;
        };
    }
}
