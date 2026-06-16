package com.example.portfolio.transactions;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionServiceTest {
    @Test
    void doesNotExposeMutableTransactionUpdates() {
        TransactionService service = new TransactionService(null, null, null, null);

        assertThatThrownBy(() -> service.replaceTransaction(UUID.randomUUID()))
                .isInstanceOf(UnsupportedOperationException.class)
                .hasMessageContaining("immutable");
    }
}
