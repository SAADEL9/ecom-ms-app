package com.saad.releveservice.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record StatementSummaryResponse(
        long id,
        String accountId,
        String month,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        Instant createdAt) {
}
