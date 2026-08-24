package com.ledger.service.model;

import java.math.BigDecimal;

public record TransactionResponse(
        String decision,
        BigDecimal resulting_balance
) {}
