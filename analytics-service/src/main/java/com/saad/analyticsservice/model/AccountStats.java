package com.saad.analyticsservice.model;

public record AccountStats(long operationCount, double totalDebit, double totalCredit) {

    public static AccountStats empty() {
        return new AccountStats(0, 0, 0);
    }

    public AccountStats add(OperationEvent event) {
        return new AccountStats(
                operationCount + 1,
                totalDebit + (event.type() == OperationType.DEBIT ? event.amount() : 0),
                totalCredit + (event.type() == OperationType.CREDIT ? event.amount() : 0));
    }
}
