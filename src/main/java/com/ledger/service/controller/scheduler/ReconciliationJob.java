package com.ledger.service.controller.scheduler;

import com.ledger.service.constants.Constants;
import com.ledger.service.model.LogReconciliation;
import com.ledger.service.model.Account;
import com.ledger.service.repository.AccountRepository;
import com.ledger.service.repository.LedgerRepository;
import com.ledger.service.repository.ReconciliationLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Component
@Slf4j
@RequiredArgsConstructor
public class ReconciliationJob {

    private final AccountRepository accountRepo;
    private final LedgerRepository ledgerRepo;
    private final ReconciliationLogRepository logRepository;

    @Scheduled(cron = "0 48 16 * * ?")
    @Transactional(readOnly = true)
    public void runReconciliation() {
        log.info(Constants.RECONCILIATION_PROCESS_INITIATE);

        int pageNumber = 0;
        final int pageSize = 1000;
        int driftCount = 0;
        long totalProcessed = 0;
        Page<Account> accountPage;

        do {
            Pageable pageable = PageRequest.of(pageNumber, pageSize);
            accountPage = accountRepo.findAll(pageable);

            for (Account account : accountPage.getContent()) {
                if (isDriftDetected(account)) {
                    driftCount++;
                }
                totalProcessed++;
            }

            log.debug(Constants.RECONCILIATION_PROCESS_PAGE, pageNumber);
            pageNumber++;

        } while (accountPage.hasNext());

        log.info(Constants.RECONCILIATION_PROCESS_END,
                totalProcessed, driftCount);
    }

    /**
     * Compara el saldo almacenado en la cuenta contra el calculado desde las entradas del ledger.
     * Retorna true si existe una discrepancia (drift) y persiste el log correspondiente.
     */
    private boolean isDriftDetected(Account account) {
        BigDecimal totalDebits = ledgerRepo.sumDebitsByAccountId(account.getId())
                .orElse(BigDecimal.ZERO);

        BigDecimal totalCredits = ledgerRepo.sumCreditsByAccountId(account.getId())
                .orElse(BigDecimal.ZERO);

        BigDecimal ledgerBalance = totalCredits.subtract(totalDebits);
        BigDecimal drift = account.getBalance().subtract(ledgerBalance);

        if (drift.compareTo(BigDecimal.ZERO) != 0) {
            LogReconciliation reconciliationLog = LogReconciliation.builder()
                    .accountId(account.getId())
                    .detectedAt(Instant.now())
                    .status(LogReconciliation.ReconciliationStatus.PENDING)
                    .build();
            logRepository.save(reconciliationLog);
            log.warn(Constants.DRIFT_FOUND,
                    account.getId(), account.getBalance(), ledgerBalance, drift);
            return true;
        }

        return false;
    }
}
