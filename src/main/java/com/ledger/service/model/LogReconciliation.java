package com.ledger.service.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "log_reconciliations")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LogReconciliation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String accountId;

    @Builder.Default
    private Instant detectedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private ReconciliationStatus status = ReconciliationStatus.PENDING;

    public enum ReconciliationStatus { PENDING, SOLVED }
}
