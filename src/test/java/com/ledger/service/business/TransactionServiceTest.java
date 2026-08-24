package com.ledger.service.business;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ledger.service.component.Exception.AccountNotFoundException;
import com.ledger.service.model.*;
import com.ledger.service.repository.AccountRepository;
import com.ledger.service.repository.IdempotencyRepository;
import com.ledger.service.repository.LedgerRepository;
import com.ledger.service.repository.OutboxRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock private AccountRepository accountRepo;
    @Mock private LedgerRepository ledgerRepo;
    @Mock private IdempotencyRepository idempotencyRepo;
    @Mock private OutboxRepository outboxRepo;
    @Spy  private ObjectMapper mapper;

    @InjectMocks
    private TransactionService transactionService;

    private static final String ACCOUNT_ID = "acc-001";
    private static final String IDEMPOTENCY_KEY = "idem-key-123";

    private TransactionRequest buildRequest(BigDecimal amount) {
        return new TransactionRequest(ACCOUNT_ID, amount, "MXN", IDEMPOTENCY_KEY);
    }

    private Account buildAccount(BigDecimal balance) {
        return Account.builder().id(ACCOUNT_ID).balance(balance).currency("MXN").version(1L).build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Idempotencia
    // ─────────────────────────────────────────────────────────────────────────



    // ─────────────────────────────────────────────────────────────────────────
    // Flujo APROBADO
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenSufficientBalance_shouldApproveAndDebitAccount() {
        Account account = buildAccount(new BigDecimal("1000.00"));
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));
        when(accountRepo.save(any())).thenReturn(account);
        when(ledgerRepo.save(any())).thenReturn(null);
        when(idempotencyRepo.save(any())).thenReturn(null);
        when(outboxRepo.save(any())).thenReturn(null);

        TransactionResponse response = transactionService.authorizeTransaction(buildRequest(new BigDecimal("200.00")));

        assertThat(response.decision()).isEqualTo("APPROVED");
        assertThat(response.resulting_balance()).isEqualByComparingTo("800.00");

        // Debe guardar dos entradas de ledger (DEBIT + CREDIT)
        verify(ledgerRepo, times(2)).save(any(LedgerEntry.class));
    }

    @Test
    void givenApprovedTransaction_shouldPublishAuthorizedEvent() {
        Account account = buildAccount(new BigDecimal("500.00"));
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        transactionService.authorizeTransaction(buildRequest(new BigDecimal("100.00")));

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("transaction.authorized");
        assertThat(captor.getValue().getStatus()).isEqualTo(OutboxEvent.EventStatus.PENDING);
    }

    @Test
    void givenExactBalance_shouldApprove() {
        Account account = buildAccount(new BigDecimal("100.00"));
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        TransactionResponse response = transactionService.authorizeTransaction(buildRequest(new BigDecimal("100.00")));

        assertThat(response.decision()).isEqualTo("APPROVED");
        assertThat(response.resulting_balance()).isEqualByComparingTo("0.00");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Flujo RECHAZADO
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenInsufficientBalance_shouldDeclineTransaction() {
        Account account = buildAccount(new BigDecimal("50.00"));
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        TransactionResponse response = transactionService.authorizeTransaction(buildRequest(new BigDecimal("100.00")));

        assertThat(response.decision()).isEqualTo("DECLINED");
        assertThat(response.resulting_balance()).isEqualByComparingTo("50.00");
        // No debe modificar el saldo ni crear entradas de ledger
        verify(accountRepo, never()).save(any());
        verify(ledgerRepo, never()).save(any());
    }

    @Test
    void givenDeclinedTransaction_shouldPublishDeclinedEvent() {
        Account account = buildAccount(new BigDecimal("10.00"));
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.of(account));

        transactionService.authorizeTransaction(buildRequest(new BigDecimal("100.00")));

        ArgumentCaptor<OutboxEvent> captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepo).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("transaction.declined");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Errores
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenNonExistentAccount_shouldThrowAccountNotFoundException() {
        when(idempotencyRepo.findById(IDEMPOTENCY_KEY)).thenReturn(Optional.empty());
        when(accountRepo.findById(ACCOUNT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                transactionService.authorizeTransaction(buildRequest(new BigDecimal("100.00"))))
                .isInstanceOf(AccountNotFoundException.class)
                .hasMessageContaining("Account not found");
    }
}
