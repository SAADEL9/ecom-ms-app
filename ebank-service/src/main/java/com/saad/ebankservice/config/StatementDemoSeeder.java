package com.saad.ebankservice.config;

import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.Date;
import java.util.List;

/** Dedicated fictional accounts for the 2026-11 statement demo; existing accounts are untouched. */
@Component
@Order(1)
@RequiredArgsConstructor
public class StatementDemoSeeder implements ApplicationRunner {

    public static final String CLIENT1_ACCOUNT_ID = "10000000-0000-4000-8000-000000000001";
    public static final String CLIENT2_ACCOUNT_ID = "10000000-0000-4000-8000-000000000002";

    private static final String BEFORE_MONTH = "2026-10-01";
    private static final List<OperationSeed> CLIENT1_OPERATIONS = List.of(
            new OperationSeed("2026-10-15T10:00:00Z", OperationType.CREDIT, 120.00),
            new OperationSeed("2026-11-05T09:30:00Z", OperationType.CREDIT, 250.00),
            new OperationSeed("2026-11-12T14:15:00Z", OperationType.DEBIT, 80.50),
            new OperationSeed("2026-11-25T16:45:00Z", OperationType.DEBIT, 40.25),
            new OperationSeed("2026-12-03T11:00:00Z", OperationType.CREDIT, 100.00),
            new OperationSeed("2026-12-10T15:30:00Z", OperationType.DEBIT, 30.00));

    private static final List<OperationSeed> CLIENT2_OPERATIONS = List.of(
            new OperationSeed("2026-10-20T11:00:00Z", OperationType.DEBIT, 50.00),
            new OperationSeed("2026-11-03T09:00:00Z", OperationType.CREDIT, 300.00),
            new OperationSeed("2026-11-18T13:30:00Z", OperationType.DEBIT, 125.75),
            new OperationSeed("2026-12-05T10:15:00Z", OperationType.CREDIT, 75.00));

    private final BankAccountRepository bankAccountRepository;
    private final AccountOperationRepository operationRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAccount(CLIENT1_ACCOUNT_ID, 1L, 500.00, CLIENT1_OPERATIONS);
        seedAccount(CLIENT2_ACCOUNT_ID, 2L, 1000.00, CLIENT2_OPERATIONS);
    }

    private void seedAccount(String accountId, long customerId, double initialBalance,
                             List<OperationSeed> operations) {
        if (bankAccountRepository.existsById(accountId)) {
            return;
        }
        BigDecimal balance = BigDecimal.valueOf(initialBalance).setScale(2, RoundingMode.HALF_UP);
        for (OperationSeed operation : operations) {
            BigDecimal amount = BigDecimal.valueOf(operation.amount()).setScale(2, RoundingMode.HALF_UP);
            balance = operation.type() == OperationType.CREDIT
                    ? balance.add(amount)
                    : balance.subtract(amount);
        }

        BankAccount account = BankAccount.builder()
                .id(accountId)
                .createdAt(Date.from(Instant.parse(BEFORE_MONTH + "T00:00:00Z")))
                .balance(balance.doubleValue())
                .type("CURRENT")
                .customerId(customerId)
                .build();
        bankAccountRepository.save(account);

        for (OperationSeed operation : operations) {
            AccountOperation entity = new AccountOperation();
            entity.setAccountId(accountId);
            entity.setType(operation.type());
            entity.setAmount(operation.amount());
            entity.setCreatedAt(Instant.parse(operation.timestamp()));
            operationRepository.save(entity);
        }
    }

    private record OperationSeed(String timestamp, OperationType type, double amount) {
    }
}
