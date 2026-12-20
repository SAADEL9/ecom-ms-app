package com.saad.analyticsservice.dto;

import com.saad.analyticsservice.model.AccountStats;
import org.apache.kafka.streams.kstream.Windowed;

import java.time.Instant;

public record WindowStatsView(
        String accountId,
        Instant windowStart,
        Instant windowEnd,
        long operationCount,
        double totalDebit,
        double totalCredit) {

    public static WindowStatsView from(Windowed<String> key, AccountStats stats) {
        return new WindowStatsView(
                key.key(),
                key.window().startTime(),
                key.window().endTime(),
                stats.operationCount(),
                stats.totalDebit(),
                stats.totalCredit());
    }
}
