package com.example.portfolio.clients;

import com.example.portfolio.common.RiskCategory;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class ClientDtos {
    private ClientDtos() {
    }

    public record ClientRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotBlank String country,
            @Min(18) @Max(100) int age,
            @NotNull InvestmentHorizon investmentHorizon,
            @NotNull LiquidityNeeds liquidityNeeds,
            @NotNull IncomeStability incomeStability,
            @NotNull RiskTolerance riskTolerance,
            @NotNull InvestmentObjective investmentObjective
    ) {
    }

    public record ClientResponse(
            UUID id,
            String name,
            String email,
            String country,
            int age,
            InvestmentHorizon investmentHorizon,
            LiquidityNeeds liquidityNeeds,
            IncomeStability incomeStability,
            RiskTolerance riskTolerance,
            InvestmentObjective investmentObjective,
            int riskScore,
            RiskCategory riskCategory,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static ClientResponse from(ClientProfile client) {
            return new ClientResponse(
                    client.getId(),
                    client.getName(),
                    client.getEmail(),
                    client.getCountry(),
                    client.getAge(),
                    client.getInvestmentHorizon(),
                    client.getLiquidityNeeds(),
                    client.getIncomeStability(),
                    client.getRiskTolerance(),
                    client.getInvestmentObjective(),
                    client.getRiskScore(),
                    client.getRiskCategory(),
                    client.getCreatedAt(),
                    client.getUpdatedAt()
            );
        }
    }
}
