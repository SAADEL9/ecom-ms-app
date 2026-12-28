package com.saad.ebankservice;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class EbankServiceApplicationTests {

    @Autowired
    private BankAccountRepository bankAccountRepository;

    @Test
    void contextLoads() {
    }

    @Test
    void seedsOneAccountForEachDemoClient() {
        List<BankAccount> accounts = bankAccountRepository.findAll();

        assertEquals(2, accounts.size());
        assertEquals(Set.of(1L, 2L), accounts.stream()
                .map(BankAccount::getCustomerId)
                .collect(Collectors.toSet()));
    }
}
