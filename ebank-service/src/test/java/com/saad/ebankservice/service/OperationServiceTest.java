package com.saad.ebankservice.service;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OperationServiceTest {

    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private AccountOperationRepository operationRepository;
    @Mock
    private ApplicationEventPublisher events;
    @InjectMocks
    private OperationService service;

    @Test
    void debitGreaterThanBalanceIsRejected() {
        BankAccount account = BankAccount.builder().id("acc-1").balance(100).build();
        when(bankAccountRepository.findById("acc-1")).thenReturn(Optional.of(account));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.register("acc-1", OperationType.DEBIT, 150));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        assertEquals(100, account.getBalance());
        verifyNoInteractions(operationRepository, events);
    }

    @Test
    void statementsForAnotherCustomerAreRejected() {
        BankAccount account = BankAccount.builder().id("acc-1").customerId(7).build();
        when(bankAccountRepository.findById("acc-1")).thenReturn(Optional.of(account));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.byAccountForCustomer("acc-1", 42L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(operationRepository);
    }

    @Test
    void statementsForOwnAccountAreReturned() {
        BankAccount account = BankAccount.builder().id("acc-1").customerId(42).build();
        when(bankAccountRepository.findById("acc-1")).thenReturn(Optional.of(account));
        when(operationRepository.findByAccountIdOrderByCreatedAtDesc("acc-1")).thenReturn(List.of());

        assertTrue(service.byAccountForCustomer("acc-1", 42L).isEmpty());
    }
}
