package com.saad.releveservice.batch;

import java.math.BigDecimal;
import java.util.List;

public record StatementCandidate(
        String accountId,
        long customerId,
        String month,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        BigDecimal totalCredits,
        BigDecimal totalDebits,
        List<StatementLineCandidate> lines) {
}
