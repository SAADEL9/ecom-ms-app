package com.saad.customerservice.service;

import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.repository.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;
    @InjectMocks
    private CustomerService service;

    @Test
    void linkKeycloakSubStoresTrimmedSub() {
        Customer customer = Customer.builder().id(1L).name("A").email("a@test").build();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.findByKeycloakSub("sub-1")).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer linked = service.linkKeycloakSub(1L, "  sub-1  ");

        assertEquals("sub-1", linked.getKeycloakSub());
        verify(customerRepository).save(customer);
    }

    @Test
    void linkKeycloakSubRejectsSubAlreadyLinkedToAnotherCustomer() {
        Customer customer = Customer.builder().id(1L).build();
        Customer other = Customer.builder().id(2L).keycloakSub("sub-1").build();
        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerRepository.findByKeycloakSub("sub-1")).thenReturn(Optional.of(other));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.linkKeycloakSub(1L, "sub-1"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    @Test
    void linkKeycloakSubRejectsBlankSub() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.linkKeycloakSub(1L, "  "));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void createCustomerIgnoresSuppliedIdAndStoresTrimmedKeycloakSub() {
        when(customerRepository.findByKeycloakSub("sub-1")).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer created = service.createCustomer(Customer.builder()
                .id(99L).name("New").email("new@test").keycloakSub(" sub-1 ").build());

        assertNull(created.getId());
        assertEquals("sub-1", created.getKeycloakSub());
        verify(customerRepository).save(created);
    }

    @Test
    void createCustomerRejectsDuplicateKeycloakSub() {
        Customer existing = Customer.builder().id(1L).keycloakSub("sub-1").build();
        when(customerRepository.findByKeycloakSub("sub-1")).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.createCustomer(Customer.builder()
                        .id(2L).name("Other").email("other@test").keycloakSub("sub-1").build()));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(customerRepository, never()).save(any(Customer.class));
    }

    @Test
    void mcpSaveCustomerIgnoresSuppliedIdAndKeycloakSub() {
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer saved = service.saveCustomer(Customer.builder()
                .id(1L).name("Bot").email("bot@test").keycloakSub("sub-hijack").build());

        assertNull(saved.getId());
        assertNull(saved.getKeycloakSub());
        verify(customerRepository, never()).findByKeycloakSub(anyString());
    }
}
