package com.saad.releveservice.batch;

import com.saad.releveservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.Instant;

public record StatementLineCandidate(
        long operationId,
        OperationType type,
        BigDecimal amount,
        Instant operationDate) {
}
