package com.example.portfolio.clients;

import com.example.portfolio.auth.Advisor;
import com.example.portfolio.common.RiskCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class ClientProfile {
    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "advisor_id", nullable = false)
    private Advisor advisor;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String email;

    @Column(nullable = false)
    private String country;

    @Column(nullable = false)
    private int age;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment_horizon", nullable = false)
    private InvestmentHorizon investmentHorizon;

    @Enumerated(EnumType.STRING)
    @Column(name = "liquidity_needs", nullable = false)
    private LiquidityNeeds liquidityNeeds;

    @Enumerated(EnumType.STRING)
    @Column(name = "income_stability", nullable = false)
    private IncomeStability incomeStability;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_tolerance", nullable = false)
    private RiskTolerance riskTolerance;

    @Enumerated(EnumType.STRING)
    @Column(name = "investment_objective", nullable = false)
    private InvestmentObjective investmentObjective;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_category", nullable = false)
    private RiskCategory riskCategory;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected ClientProfile() {
    }

    public ClientProfile(Advisor advisor) {
        this.advisor = advisor;
    }

    public void updateFrom(ClientDtos.ClientRequest request, int score, RiskCategory category) {
        this.name = request.name();
        this.email = request.email().toLowerCase();
        this.country = request.country();
        this.age = request.age();
        this.investmentHorizon = request.investmentHorizon();
        this.liquidityNeeds = request.liquidityNeeds();
        this.incomeStability = request.incomeStability();
        this.riskTolerance = request.riskTolerance();
        this.investmentObjective = request.investmentObjective();
        this.riskScore = score;
        this.riskCategory = category;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Advisor getAdvisor() {
        return advisor;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getCountry() {
        return country;
    }

    public int getAge() {
        return age;
    }

    public InvestmentHorizon getInvestmentHorizon() {
        return investmentHorizon;
    }

    public LiquidityNeeds getLiquidityNeeds() {
        return liquidityNeeds;
    }

    public IncomeStability getIncomeStability() {
        return incomeStability;
    }

    public RiskTolerance getRiskTolerance() {
        return riskTolerance;
    }

    public InvestmentObjective getInvestmentObjective() {
        return investmentObjective;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public RiskCategory getRiskCategory() {
        return riskCategory;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
