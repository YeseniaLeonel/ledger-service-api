package com.ledger.service.repository;

import com.ledger.service.model.LogReconciliation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReconciliationLogRepository extends JpaRepository<LogReconciliation, UUID> {
}
