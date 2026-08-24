package com.ledger.service.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record TransactionRequest(
        @NotBlank(message = "account_id es obligatorio")
        String account_id,

        @NotNull(message = "amount es obligatorio")
        @Positive(message = "amount debe ser mayor a cero")
        BigDecimal amount,

        @NotBlank(message = "currency es obligatorio")
        String currency,

        @NotBlank(message = "idempotency_key es obligatorio")
        String idempotency_key
) {}
