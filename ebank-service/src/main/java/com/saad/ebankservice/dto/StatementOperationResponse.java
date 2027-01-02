package com.saad.ebankservice.dto;

import com.saad.ebankservice.entities.OperationType;

import java.math.BigDecimal;
import java.time.Instant;

public record StatementOperationResponse(
        long id,
        OperationType type,
        BigDecimal amount,
        Instant createdAt) {
}
