package com.saad.ebankservice.dto;

import java.math.BigDecimal;
import java.util.List;

public record StatementAccountDataResponse(
        String accountId,
        long customerId,
        BigDecimal openingBalance,
        List<StatementOperationResponse> monthOperations,
        BigDecimal closingBalance) {
}
