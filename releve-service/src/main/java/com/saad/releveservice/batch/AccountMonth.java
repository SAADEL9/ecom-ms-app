package com.saad.releveservice.batch;

import java.time.Instant;
import java.time.YearMonth;

public record AccountMonth(
        String accountId,
        YearMonth month,
        Instant from,
        Instant to) {
}
