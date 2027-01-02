package com.saad.releveservice.dto;

import com.saad.releveservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.Instant;

public record StatementLineResponse(
        long id,
        long operationId,
        OperationType type,
        BigDecimal amount,
        Instant operationDate) {
}
