package com.ledger.service.repository;

import com.ledger.service.model.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LedgerRepository extends JpaRepository<LedgerEntry, UUID> {

    @Query("SELECT SUM(l.amount) FROM LedgerEntry l WHERE l.accountId = :accountId AND l.type = 'DEBIT'")
    Optional<BigDecimal> sumDebitsByAccountId(@Param("accountId") String accountId);

    @Query("SELECT SUM(l.amount) FROM LedgerEntry l WHERE l.accountId = :accountId AND l.type = 'CREDIT'")
    Optional<BigDecimal> sumCreditsByAccountId(@Param("accountId") String accountId);
}
