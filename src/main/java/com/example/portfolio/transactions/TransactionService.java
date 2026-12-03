package com.example.portfolio.transactions;

import com.example.portfolio.audit.AuditService;
import com.example.portfolio.auth.Advisor;
import com.example.portfolio.auth.AdvisorRepository;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.UUID;

import static com.example.portfolio.transactions.TransactionDtos.ReversalRequest;
import static com.example.portfolio.transactions.TransactionDtos.TransactionLedgerResponse;
import static com.example.portfolio.transactions.TransactionDtos.TransactionRequest;
import static com.example.portfolio.transactions.TransactionDtos.TransactionResponse;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final AdvisorRepository advisorRepository;
    private final ClientService clientService;
    private final AuditService auditService;

    public TransactionService(
            TransactionRepository transactionRepository,
            AdvisorRepository advisorRepository,
            ClientService clientService,
            AuditService auditService
    ) {
        this.transactionRepository = transactionRepository;
        this.advisorRepository = advisorRepository;
        this.clientService = clientService;
        this.auditService = auditService;
    }

    @Transactional
    public TransactionResponse record(UUID advisorId, UUID clientId, TransactionRequest request) {
        if (request.type() == TransactionType.REVERSAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Use the reversal endpoint to reverse a transaction");
        }
        Advisor advisor = advisor(advisorId);
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        TransactionRecord saved = transactionRepository.save(new TransactionRecord(
                client,
                request.type(),
                request.symbol(),
                request.assetClass(),
                request.amount().setScale(2, RoundingMode.HALF_UP),
                request.currency(),
                request.description(),
                null,
                advisor
        ));
        auditService.log("TRANSACTION_ADDED", advisorId, clientId,
                "Recorded " + saved.getType() + " transaction for " + saved.getAmount() + " " + saved.getCurrency());
        return TransactionResponse.from(saved);
    }

    @Transactional
    public TransactionResponse reverse(UUID advisorId, UUID clientId, UUID transactionId, ReversalRequest request) {
        Advisor advisor = advisor(advisorId);
        ClientProfile client = clientService.getOwnedClient(advisorId, clientId);
        TransactionRecord original = transactionRepository.findByIdAndClientId(transactionId, clientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Transaction not found"));
        if (original.getType() == TransactionType.REVERSAL) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A reversal cannot itself be reversed");
        }
        if (transactionRepository.existsByReversalOf(original.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "This transaction has already been reversed");
        }
        TransactionRecord reversal = transactionRepository.save(new TransactionRecord(
                client,
                TransactionType.REVERSAL,
                original.getSymbol(),
                original.getAssetClass(),
                original.getAmount().negate(),
                original.getCurrency(),
                "Reversal of " + original.getId() + ": " + request.reason(),
                original.getId(),
                advisor
        ));
        auditService.log("TRANSACTION_REVERSED", advisorId, clientId,
                "Reversed " + original.getType() + " of " + original.getAmount() + " " + original.getCurrency()
                        + ": " + request.reason());
        return TransactionResponse.from(reversal);
    }

    @Transactional(readOnly = true)
    public TransactionLedgerResponse list(UUID advisorId, UUID clientId) {
        clientService.getOwnedClient(advisorId, clientId);
        return new TransactionLedgerResponse(transactionRepository.findByClientIdOrderByCreatedAtDesc(clientId).stream()
                .map(TransactionResponse::from)
                .toList());
    }

    public void replaceTransaction(UUID ignoredTransactionId) {
        throw new UnsupportedOperationException("Transaction records are immutable; create a reversal transaction instead");
    }

    private Advisor advisor(UUID advisorId) {
        return advisorRepository.findById(advisorId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Advisor not found"));
    }
}
