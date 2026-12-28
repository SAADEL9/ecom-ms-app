package com.saad.creditservice.service;

import com.saad.creditservice.entities.CreditNotification;
import com.saad.creditservice.entities.CreditStatus;
import com.saad.creditservice.events.CreditDecisionEvent;
import com.saad.creditservice.repository.CreditNotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreditNotificationService {

    private final CreditNotificationRepository repo;

    /** Idempotent: the same decision event delivered again does not create another notification. */
    public void handle(CreditDecisionEvent event) {
        if (event == null || isBlank(event.eventId()) || isBlank(event.customerId()) || isBlank(event.reference())
                || event.status() == null || event.status() == CreditStatus.EN_ATTENTE || event.decidedAt() == null) {
            log.warn("Ignoring invalid credit decision event: {}", event);
            return;
        }
        if (repo.existsByEventId(event.eventId())) {
            return;
        }
        CreditNotification notification = new CreditNotification();
        notification.setEventId(event.eventId());
        notification.setCustomerId(event.customerId());
        notification.setReference(event.reference());
        notification.setStatus(event.status());
        notification.setReason(event.reason());
        notification.setDecidedAt(event.decidedAt());
        try {
            repo.saveAndFlush(notification);
        } catch (DataIntegrityViolationException ex) {
            // Concurrent duplicate delivery: the unique event_id constraint keeps a single row.
            log.debug("Duplicate credit decision event ignored: {}", event.eventId());
        }
    }

    @Transactional(readOnly = true)
    public List<CreditNotification> forCustomer(String customerId) {
        return repo.findByCustomerIdOrderByDecidedAtDesc(customerId);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
