package com.saad.creditservice.service;

import com.saad.creditservice.entities.Channel;
import com.saad.creditservice.entities.CreditRequest;
import com.saad.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreditServiceTest {

    private final CreditRequestRepository repo = mock(CreditRequestRepository.class);
    private final CreditService service = new CreditService(repo);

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
}
