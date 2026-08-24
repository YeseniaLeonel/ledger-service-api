package com.ledger.service.business.scheduler;

import com.ledger.service.controller.scheduler.ReconciliationJob;
import com.ledger.service.model.Account;
import com.ledger.service.model.LogReconciliation;
import com.ledger.service.repository.AccountRepository;
import com.ledger.service.repository.LedgerRepository;
import com.ledger.service.repository.ReconciliationLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReconciliationJobTest {

    @Mock private AccountRepository accountRepo;
    @Mock private LedgerRepository ledgerRepo;
    @Mock private ReconciliationLogRepository logRepository;

    @InjectMocks
    private ReconciliationJob reconciliationJob;

    private Account buildAccount(String id, BigDecimal balance) {
        return Account.builder().id(id).balance(balance).currency("MXN").version(1L).build();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Sin discrepancias
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenBalanceMatchesLedger_shouldNotPersistDriftLog() {
        Account account = buildAccount("acc-001", new BigDecimal("800.00"));
        Page<Account> page = new PageImpl<>(List.of(account));

        when(accountRepo.findAll(any(Pageable.class))).thenReturn(page);
        // créditos - débitos = 800 → coincide con balance
        when(ledgerRepo.sumDebitsByAccountId("acc-001")).thenReturn(Optional.of(new BigDecimal("200.00")));
        when(ledgerRepo.sumCreditsByAccountId("acc-001")).thenReturn(Optional.of(new BigDecimal("1000.00")));

        reconciliationJob.runReconciliation();

        verifyNoInteractions(logRepository);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Con discrepancias
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenBalanceMismatch_shouldPersistDriftLog() {
        Account account = buildAccount("acc-002", new BigDecimal("900.00"));
        Page<Account> page = new PageImpl<>(List.of(account));

        when(accountRepo.findAll(any(Pageable.class))).thenReturn(page);
        // ledger dice 800, pero account tiene 900 → drift de 100
        when(ledgerRepo.sumDebitsByAccountId("acc-002")).thenReturn(Optional.of(new BigDecimal("200.00")));
        when(ledgerRepo.sumCreditsByAccountId("acc-002")).thenReturn(Optional.of(new BigDecimal("1000.00")));
        // créditos(1000) - débitos(200) = 800 → balance(900) - 800 = drift 100

        // Sobre-escribimos el balance para forzar discrepancia
        account.setBalance(new BigDecimal("950.00")); // ledgerBalance=800, drift=150

        reconciliationJob.runReconciliation();

        ArgumentCaptor<LogReconciliation> captor = ArgumentCaptor.forClass(LogReconciliation.class);
        verify(logRepository).save(captor.capture());
        assertThat(captor.getValue().getAccountId()).isEqualTo("acc-002");
        assertThat(captor.getValue().getStatus())
                .isEqualTo(LogReconciliation.ReconciliationStatus.PENDING);
        assertThat(captor.getValue().getDetectedAt()).isNotNull();
    }

    @Test
    void givenMultipleAccounts_shouldDetectOnlyDriftingOnes() {
        Account okAccount   = buildAccount("acc-ok",    new BigDecimal("500.00"));
        Account driftAccount = buildAccount("acc-drift", new BigDecimal("999.00"));
        Page<Account> page  = new PageImpl<>(List.of(okAccount, driftAccount));

        when(accountRepo.findAll(any(Pageable.class))).thenReturn(page);

        // acc-ok: créditos(1000) - débitos(500) = 500 → balance=500 ✓
        when(ledgerRepo.sumDebitsByAccountId("acc-ok")).thenReturn(Optional.of(new BigDecimal("500.00")));
        when(ledgerRepo.sumCreditsByAccountId("acc-ok")).thenReturn(Optional.of(new BigDecimal("1000.00")));

        // acc-drift: créditos(1000) - débitos(500) = 500 → balance=999 ✗
        when(ledgerRepo.sumDebitsByAccountId("acc-drift")).thenReturn(Optional.of(new BigDecimal("500.00")));
        when(ledgerRepo.sumCreditsByAccountId("acc-drift")).thenReturn(Optional.of(new BigDecimal("1000.00")));

        reconciliationJob.runReconciliation();

        // Solo acc-drift debe generar log
        verify(logRepository, times(1)).save(any(LogReconciliation.class));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Valores nulos en ledger (cuenta nueva sin entradas)
    // ─────────────────────────────────────────────────────────────────────────

    @Test
    void givenNoLedgerEntries_andZeroBalance_shouldNotDetectDrift() {
        Account account = buildAccount("acc-new", BigDecimal.ZERO);
        Page<Account> page = new PageImpl<>(List.of(account));

        when(accountRepo.findAll(any(Pageable.class))).thenReturn(page);
        when(ledgerRepo.sumDebitsByAccountId("acc-new")).thenReturn(Optional.empty());
        when(ledgerRepo.sumCreditsByAccountId("acc-new")).thenReturn(Optional.empty());

        reconciliationJob.runReconciliation();

        verifyNoInteractions(logRepository);
    }

    @Test
    void givenNoLedgerEntries_andNonZeroBalance_shouldDetectDrift() {
        Account account = buildAccount("acc-ghost", new BigDecimal("100.00"));
        Page<Account> page = new PageImpl<>(List.of(account));

        when(accountRepo.findAll(any(Pageable.class))).thenReturn(page);
        when(ledgerRepo.sumDebitsByAccountId("acc-ghost")).thenReturn(Optional.empty());
        when(ledgerRepo.sumCreditsByAccountId("acc-ghost")).thenReturn(Optional.empty());

        reconciliationJob.runReconciliation();

        verify(logRepository).save(any(LogReconciliation.class));
    }
}
