package com.ledger.service.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ledger_entries")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LedgerEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private String accountId;
    private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    private EntryType type;
    private String idempotencyKey;
    private Instant createdAt;

    public enum EntryType { DEBIT, CREDIT }
}