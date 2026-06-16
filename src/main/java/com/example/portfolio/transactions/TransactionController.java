package com.example.portfolio.transactions;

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

import java.util.UUID;

import static com.example.portfolio.transactions.TransactionDtos.ReversalRequest;
import static com.example.portfolio.transactions.TransactionDtos.TransactionLedgerResponse;
import static com.example.portfolio.transactions.TransactionDtos.TransactionRequest;
import static com.example.portfolio.transactions.TransactionDtos.TransactionResponse;

@RestController
@RequestMapping("/api/v1/clients/{clientId}/transactions")
public class TransactionController {
    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record an immutable transaction")
    TransactionResponse record(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @Valid @RequestBody TransactionRequest request
    ) {
        return transactionService.record(advisor.id(), clientId, request);
    }

    @PostMapping("/{transactionId}/reversals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a reversal transaction")
    TransactionResponse reverse(
            @AuthenticationPrincipal AdvisorPrincipal advisor,
            @PathVariable UUID clientId,
            @PathVariable UUID transactionId,
            @Valid @RequestBody ReversalRequest request
    ) {
        return transactionService.reverse(advisor.id(), clientId, transactionId, request);
    }

    @GetMapping
    @Operation(summary = "View the transaction ledger")
    TransactionLedgerResponse list(@AuthenticationPrincipal AdvisorPrincipal advisor, @PathVariable UUID clientId) {
        return transactionService.list(advisor.id(), clientId);
    }
}
