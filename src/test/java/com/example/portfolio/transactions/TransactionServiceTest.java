package com.example.portfolio.transactions;

import com.example.portfolio.auth.Advisor;
import com.example.portfolio.auth.AdvisorRepository;
import com.example.portfolio.clients.ClientProfile;
import com.example.portfolio.clients.ClientService;
import com.example.portfolio.common.ApiException;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static com.example.portfolio.transactions.TransactionDtos.ReversalRequest;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TransactionServiceTest {
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final AdvisorRepository advisorRepository = mock(AdvisorRepository.class);
    private final ClientService clientService = mock(ClientService.class);
    private final TransactionService service =
            new TransactionService(transactionRepository, advisorRepository, clientService, null);
    private final UUID advisorId = UUID.randomUUID();
    private final UUID clientId = UUID.randomUUID();

    @Test
    void doesNotExposeMutableTransactionUpdates() {
        assertThatThrownBy(() -> service.replaceTransaction(UUID.randomUUID()))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("immutable");
    }

    @Test
    void refusesToReverseAReversal() {
        TransactionRecord reversal = existingTransaction(TransactionType.REVERSAL);

        assertThatThrownBy(() -> service.reverse(advisorId, clientId, reversal.getId(), new ReversalRequest("oops")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot itself be reversed");
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void refusesToReverseTheSameTransactionTwice() {
        TransactionRecord deposit = existingTransaction(TransactionType.DEPOSIT);
        when(transactionRepository.existsByReversalOf(deposit.getId())).thenReturn(true);

        assertThatThrownBy(() -> service.reverse(advisorId, clientId, deposit.getId(), new ReversalRequest("duplicate")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("already been reversed");
        verify(transactionRepository, never()).save(any());
    }

    private TransactionRecord existingTransaction(TransactionType type) {
        UUID transactionId = UUID.randomUUID();
        TransactionRecord transaction = mock(TransactionRecord.class);
        when(transaction.getId()).thenReturn(transactionId);
        when(transaction.getType()).thenReturn(type);
        when(advisorRepository.findById(advisorId)).thenReturn(Optional.of(mock(Advisor.class)));
        when(clientService.getOwnedClient(advisorId, clientId)).thenReturn(mock(ClientProfile.class));
        when(transactionRepository.findByIdAndClientId(transactionId, clientId)).thenReturn(Optional.of(transaction));
        return transaction;
    }
}
