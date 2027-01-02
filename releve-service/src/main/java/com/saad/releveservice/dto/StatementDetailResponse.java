package com.saad.releveservice.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record StatementDetailResponse(
        long id,
        String accountId,
        String month,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        Instant createdAt,
        List<StatementLineResponse> operations) {
}
