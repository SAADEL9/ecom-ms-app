package com.saad.creditservice.events;

import com.saad.creditservice.entities.CreditStatus;

import java.time.Instant;

public record CreditDecisionEvent(
        String eventId,
        String reference,
        String customerId,
        CreditStatus status,
        String reason,
        Instant decidedAt) {
}
