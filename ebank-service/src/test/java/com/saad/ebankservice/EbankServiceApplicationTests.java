package com.saad.ebankservice;

import com.saad.ebankservice.config.StatementDemoSeeder;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ebank-test-db;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class EbankServiceApplicationTests {

    @Autowired
    private BankAccountRepository bankAccountRepository;

    @Autowired
    private AccountOperationRepository operationRepository;

    @Autowired
    private StatementDemoSeeder statementDemoSeeder;

    @Test
    void contextLoads() {
    }

    @Test
    void seedsDefaultAccountsAndDedicatedStatementDemoAccounts() {
        List<BankAccount> accounts = bankAccountRepository.findAll();

        assertEquals(4, accounts.size());
        assertEquals(Set.of(1L, 2L), accounts.stream()
                .map(BankAccount::getCustomerId)
                .collect(Collectors.toSet()));

        List<BankAccount> defaultAccounts = accounts.stream()
                .filter(a -> !a.getId().startsWith("10000000-"))
                .toList();
        assertEquals(2, defaultAccounts.size());
        for (BankAccount defaultAccount : defaultAccounts) {
            assertTrue(operationRepository.findByAccountIdOrderByCreatedAtDesc(defaultAccount.getId()).isEmpty());
        }
        assertEquals(6, operationRepository.findByAccountIdOrderByCreatedAtDesc(
                StatementDemoSeeder.CLIENT1_ACCOUNT_ID).size());
        assertEquals(4, operationRepository.findByAccountIdOrderByCreatedAtDesc(
                StatementDemoSeeder.CLIENT2_ACCOUNT_ID).size());

        statementDemoSeeder.run(null);

        assertEquals(4, bankAccountRepository.count());
        assertEquals(10, operationRepository.count());
    }
}
