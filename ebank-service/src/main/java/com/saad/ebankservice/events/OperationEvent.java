package com.saad.ebankservice.events;

import com.saad.ebankservice.entities.OperationType;

public record OperationEvent(
        String eventId,
        String accountId,
        OperationType type,
        double amount,
        String timestamp) {
}
