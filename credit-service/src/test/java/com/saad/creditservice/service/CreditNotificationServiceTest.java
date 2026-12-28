package com.saad.creditservice.service;

import com.saad.creditservice.entities.CreditNotification;
import com.saad.creditservice.entities.CreditStatus;
import com.saad.creditservice.events.CreditDecisionEvent;
import com.saad.creditservice.repository.CreditNotificationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CreditNotificationServiceTest {

    private final CreditNotificationRepository repo = mock(CreditNotificationRepository.class);
    private final CreditNotificationService service = new CreditNotificationService(repo);
    private final Instant decidedAt = Instant.parse("2026-12-28T12:00:00Z");
    private final CreditDecisionEvent event = new CreditDecisionEvent(
            "evt-1", "CR-20261228-ABC123", "sub-1", CreditStatus.ACCEPTEE, "approved", decidedAt);

    @Test
    void duplicateDecisionEventCreatesOneNotification() {
        when(repo.existsByEventId("evt-1")).thenReturn(false, true);

        service.handle(event);
        service.handle(event);

        ArgumentCaptor<CreditNotification> captor = ArgumentCaptor.forClass(CreditNotification.class);
        verify(repo, times(1)).saveAndFlush(captor.capture());
        CreditNotification saved = captor.getValue();
        assertEquals("evt-1", saved.getEventId());
        assertEquals("sub-1", saved.getCustomerId());
        assertEquals("CR-20261228-ABC123", saved.getReference());
        assertEquals(CreditStatus.ACCEPTEE, saved.getStatus());
        assertEquals("approved", saved.getReason());
        assertEquals(decidedAt, saved.getDecidedAt());
    }

    @Test
    void concurrentDuplicateViolatingUniqueConstraintIsIgnored() {
        when(repo.existsByEventId("evt-1")).thenReturn(false);
        when(repo.saveAndFlush(any(CreditNotification.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate event_id"));

        assertDoesNotThrow(() -> service.handle(event));
    }

    @Test
    void invalidEventsAreIgnored() {
        service.handle(null);
        service.handle(new CreditDecisionEvent("", "CR-1", "sub-1", CreditStatus.ACCEPTEE, null, decidedAt));
        service.handle(new CreditDecisionEvent("evt-2", "CR-1", "sub-1", CreditStatus.EN_ATTENTE, null, decidedAt));
        service.handle(new CreditDecisionEvent("evt-3", "CR-1", "sub-1", CreditStatus.ACCEPTEE, null, null));

        verifyNoInteractions(repo);
    }

    @Test
    void listsNotificationsForCustomer() {
        CreditNotification n = new CreditNotification();
        n.setEventId("evt-1");
        when(repo.findByCustomerIdOrderByDecidedAtDesc("sub-1")).thenReturn(List.of(n));

        assertEquals(List.of(n), service.forCustomer("sub-1"));
    }
}
