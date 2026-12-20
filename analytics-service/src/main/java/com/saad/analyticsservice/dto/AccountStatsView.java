package com.saad.analyticsservice.dto;

import com.saad.analyticsservice.model.AccountStats;

public record AccountStatsView(String accountId, long operationCount, double totalDebit, double totalCredit) {

    public static AccountStatsView from(String accountId, AccountStats stats) {
        return new AccountStatsView(accountId, stats.operationCount(), stats.totalDebit(), stats.totalCredit());
    }
}
