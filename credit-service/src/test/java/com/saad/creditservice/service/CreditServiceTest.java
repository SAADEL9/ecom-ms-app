package com.saad.creditservice.service;

import com.saad.creditservice.entities.Channel;
import com.saad.creditservice.entities.CreditRequest;
import com.saad.creditservice.entities.CreditStatus;
import com.saad.creditservice.events.CreditDecisionEvent;
import com.saad.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class CreditServiceTest {

    private final CreditRequestRepository repo = mock(CreditRequestRepository.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final CreditService service = new CreditService(repo, events);

    @Test
    void rejectsInvalidAmountDurationAndCustomer() {
        assertThrows(ResponseStatusException.class,
                () -> service.create("c1", BigDecimal.ZERO, 12, Channel.DISCORD));
        assertThrows(ResponseStatusException.class,
                () -> service.create("c1", BigDecimal.TEN, 0, Channel.DISCORD));
        assertThrows(ResponseStatusException.class,
                () -> service.create("c1", BigDecimal.TEN, 361, Channel.DISCORD));
        assertThrows(ResponseStatusException.class,
                () -> service.create(" ", BigDecimal.TEN, 12, Channel.DISCORD));
    }

    @Test
    void createsDiscordRequest() {
        when(repo.existsByReference(anyString())).thenReturn(false);
        when(repo.save(any(CreditRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditRequest request = service.create("c1", BigDecimal.valueOf(500), 12, Channel.DISCORD);

        assertEquals("c1", request.getCustomerId());
        assertEquals(Channel.DISCORD, request.getChannel());
        assertTrue(request.getReference().startsWith("CR-"));
    }

    @Test
    void decisionPublishesCreditDecisionEvent() {
        CreditRequest request = new CreditRequest();
        request.setReference("CR-20261228-ABC123");
        request.setCustomerId("sub-1");
        request.setAmount(BigDecimal.valueOf(500));
        request.setDurationMonths(12);
        request.setChannel(Channel.ANGULAR);
        when(repo.findByReference("CR-20261228-ABC123")).thenReturn(Optional.of(request));
        when(repo.save(any(CreditRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        CreditRequest decided = service.decide("CR-20261228-ABC123", false, "too risky", "advisor-1");

        assertEquals(CreditStatus.REFUSEE, decided.getStatus());
        ArgumentCaptor<CreditDecisionEvent> captor = ArgumentCaptor.forClass(CreditDecisionEvent.class);
        verify(events).publishEvent(captor.capture());
        CreditDecisionEvent event = captor.getValue();
        assertNotNull(event.eventId());
        assertEquals("CR-20261228-ABC123", event.reference());
        assertEquals("sub-1", event.customerId());
        assertEquals(CreditStatus.REFUSEE, event.status());
        assertEquals("too risky", event.reason());
        assertEquals(decided.getDecidedAt(), event.decidedAt());
    }
}
