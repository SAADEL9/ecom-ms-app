package com.saad.analyticsservice.model;

public record OperationEvent(
        String eventId,
        String accountId,
        OperationType type,
        double amount,
        String timestamp) {
}
