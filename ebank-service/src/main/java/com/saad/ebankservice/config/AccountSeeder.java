package com.saad.ebankservice.config;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.repository.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.UUID;

/** Seeds demo accounts only when the database is empty; no Feign call here. */
@Component
@Order(0)
@RequiredArgsConstructor
public class AccountSeeder implements ApplicationRunner {

    private final BankAccountRepository bankAccountRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (bankAccountRepository.count() > 0) {
            return;
        }
        for (long customerId = 1; customerId <= 2; customerId++) {
            bankAccountRepository.save(BankAccount.builder()
                    .id(UUID.randomUUID().toString())
                    .createdAt(new Date())
                    .balance(1000)
                    .type("CURRENT")
                    .customerId(customerId)
                    .build());
        }
    }
}
