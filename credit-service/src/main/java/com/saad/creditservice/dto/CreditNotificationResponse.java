package com.saad.creditservice.dto;

import com.saad.creditservice.entities.CreditNotification;
import com.saad.creditservice.entities.CreditStatus;

import java.time.Instant;

public record CreditNotificationResponse(
        String eventId, String reference, CreditStatus status, String reason, Instant decidedAt) {

    public static CreditNotificationResponse from(CreditNotification n) {
        return new CreditNotificationResponse(n.getEventId(), n.getReference(), n.getStatus(),
                n.getReason(), n.getDecidedAt());
    }
}
