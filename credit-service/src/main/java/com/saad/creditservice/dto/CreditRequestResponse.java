package com.saad.creditservice.dto;

import com.saad.creditservice.entities.Channel;
import com.saad.creditservice.entities.CreditRequest;
import com.saad.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestResponse(
        String reference, String customerId, BigDecimal amount, int durationMonths,
        CreditStatus status, Channel channel, Instant createdAt,
        Instant decidedAt, String decisionReason) {

    public static CreditRequestResponse from(CreditRequest c) {
        return new CreditRequestResponse(c.getReference(), c.getCustomerId(), c.getAmount(),
                c.getDurationMonths(), c.getStatus(), c.getChannel(), c.getCreatedAt(),
                c.getDecidedAt(), c.getDecisionReason());
    }
}