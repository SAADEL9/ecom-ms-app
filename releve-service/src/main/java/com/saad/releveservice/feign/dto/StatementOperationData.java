package com.saad.releveservice.feign.dto;

import java.time.Instant;

public record StatementOperationData(
        long id,
        String type,
        double amount,
        Instant createdAt) {
}
