package com.saad.releveservice.feign.dto;

import java.util.List;

public record StatementAccountData(
        String accountId,
        long customerId,
        double openingBalance,
        List<StatementOperationData> monthOperations,
        double closingBalance) {
}
