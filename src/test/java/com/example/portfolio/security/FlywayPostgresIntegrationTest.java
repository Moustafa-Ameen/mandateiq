package com.example.portfolio.security;

import com.example.portfolio.allocation.AllocationDtos.AllocationSliceRequest;
import com.example.portfolio.allocation.AllocationDtos.TargetAllocationRequest;
import com.example.portfolio.allocation.TargetAllocationService;
import com.example.portfolio.audit.AuditDtos.AuditEntryResponse;
import com.example.portfolio.audit.AuditQueryService;
import com.example.portfolio.common.ApiException;
import com.example.portfolio.drift.DriftService;
import com.example.portfolio.transactions.TransactionDtos.ReversalRequest;
import com.example.portfolio.transactions.TransactionDtos.TransactionRequest;
import com.example.portfolio.transactions.TransactionDtos.TransactionResponse;
import com.example.portfolio.transactions.TransactionService;
import com.example.portfolio.transactions.TransactionType;
import com.example.portfolio.auth.AdvisorRepository;
import com.example.portfolio.auth.AuthDtos.LoginRequest;
import com.example.portfolio.auth.AuthService;
import com.example.portfolio.common.AssetClass;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class FlywayPostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("portfolio")
            .withUsername("portfolio")
            .withPassword("portfolio");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    private static final UUID SEED_CLIENT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private AdvisorRepository advisorRepository;

    @Autowired
    private TargetAllocationService targetAllocationService;

    @Autowired
    private AuthService authService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private AuditQueryService auditQueryService;

    @Autowired
    private DriftService driftService;

    @Test
    void reversesOnceAndRecordsItInTheActivityFeed() {
        UUID advisorId = advisorRepository.findByEmail("advisor@example.com").orElseThrow().getId();
        TransactionResponse deposit = transactionService.record(advisorId, SEED_CLIENT_ID, new TransactionRequest(
                TransactionType.DEPOSIT, "CASH", AssetClass.CASH, BigDecimal.valueOf(2500), "USD", "Integration deposit"));

        TransactionResponse reversal = transactionService.reverse(advisorId, SEED_CLIENT_ID, deposit.id(), new ReversalRequest("Entered twice"));
        assertThat(reversal.reversalOf()).isEqualTo(deposit.id());
        assertThat(reversal.amount()).isEqualByComparingTo("-2500");

        assertThatThrownBy(() -> transactionService.reverse(advisorId, SEED_CLIENT_ID, deposit.id(), new ReversalRequest("again")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already been reversed");

        driftService.report(advisorId, SEED_CLIENT_ID, null);
        List<AuditEntryResponse> changes = auditQueryService.feed(advisorId, SEED_CLIENT_ID, false, 50).entries();
        assertThat(changes.get(0).actionType()).isEqualTo("TRANSACTION_REVERSED");
        assertThat(changes.get(0).summary()).contains("Entered twice");
        assertThat(changes.get(0).clientName()).isNotBlank();
        assertThat(changes).noneMatch(entry -> entry.actionType().equals("DRIFT_REPORT_GENERATED"));
        assertThat(auditQueryService.feed(advisorId, SEED_CLIENT_ID, true, 50).entries())
                .anyMatch(entry -> entry.actionType().equals("DRIFT_REPORT_GENERATED"));
    }

    @Test
    void activityFeedRejectsAnotherAdvisorsClient() {
        assertThatThrownBy(() -> auditQueryService.feed(UUID.randomUUID(), SEED_CLIENT_ID, false, 50))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void seededAdvisorCanLogInWithDocumentedPassword() {
        assertThat(authService.login(new LoginRequest("advisor@example.com", "password")).token()).isNotBlank();
    }

    @Test
    void appliesFlywayMigrationsAndLoadsSeedAdvisor() {
        assertThat(advisorRepository.findByEmail("advisor@example.com")).isPresent();
    }

    @Test
    void replacesAnExistingTargetAllocationWithoutUniqueConstraintViolation() {
        UUID advisorId = advisorRepository.findByEmail("advisor@example.com").orElseThrow().getId();
        TargetAllocationRequest request = new TargetAllocationRequest(List.of(
                slice(AssetClass.GLOBAL_EQUITY, 45),
                slice(AssetClass.GCC_EQUITY, 20),
                slice(AssetClass.BONDS, 15),
                slice(AssetClass.CASH, 5),
                slice(AssetClass.ALTERNATIVES, 10),
                slice(AssetClass.REAL_ESTATE, 5)
        ));

        targetAllocationService.replace(advisorId, SEED_CLIENT_ID, request);
        targetAllocationService.replace(advisorId, SEED_CLIENT_ID, request);

        assertThat(targetAllocationService.get(advisorId, SEED_CLIENT_ID).allocations()).hasSize(6);
    }

    private static AllocationSliceRequest slice(AssetClass assetClass, int percentage) {
        return new AllocationSliceRequest(assetClass, BigDecimal.valueOf(percentage));
    }
}
