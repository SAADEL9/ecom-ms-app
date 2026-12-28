package com.saad.ebankservice.service;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.feign.CustomerRestClient;
import com.saad.ebankservice.model.Customer;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EbankServiceTest {

    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private CustomerRestClient customerRestClient;
    @InjectMocks
    private EbankService service;

    @Test
    void listsAccountsByNumericCustomerIdResolvedFromCurrentCustomer() {
        when(customerRestClient.getCurrentCustomer()).thenReturn(Customer.builder().id(42L).build());
        when(bankAccountRepository.findByCustomerId(42L))
                .thenReturn(List.of(BankAccount.builder().id("acc-1").customerId(42).build()));

        List<BankAccount> accounts = service.getBankAccountsForCurrentCustomer();

        assertEquals(1, accounts.size());
        assertEquals("acc-1", accounts.get(0).getId());
    }

    @Test
    void failsClosedWhenCurrentUserHasNoLinkedCustomer() {
        when(customerRestClient.getCurrentCustomer()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.getBankAccountsForCurrentCustomer());

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void rejectsAccountOwnedByAnotherCustomer() {
        when(customerRestClient.getCurrentCustomer()).thenReturn(Customer.builder().id(42L).build());
        when(bankAccountRepository.findById("acc-1"))
                .thenReturn(Optional.of(BankAccount.builder().id("acc-1").customerId(7).build()));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.getBankAccountForCurrentCustomer("acc-1"));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    }

    @Test
    void returnsOwnedAccountWithCustomerDetails() {
        when(customerRestClient.getCurrentCustomer()).thenReturn(Customer.builder().id(42L).build());
        when(bankAccountRepository.findById("acc-1"))
                .thenReturn(Optional.of(BankAccount.builder().id("acc-1").customerId(42).build()));
        Customer customer = Customer.builder().id(42L).name("Client").build();
        when(customerRestClient.getCustomerById(42L)).thenReturn(customer);

        BankAccount account = service.getBankAccountForCurrentCustomer("acc-1");

        assertEquals("acc-1", account.getId());
        assertEquals(customer, account.getCustomer());
    }
}
