package com.saad.ebankservice.service;

import com.saad.ebankservice.dto.OperationRequest;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.events.OperationEvent;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OperationService {

    private final BankAccountRepository bankAccountRepository;
    private final AccountOperationRepository operationRepository;
    private final ApplicationEventPublisher events;

    @Transactional
    public AccountOperation register(String accountId, OperationType type, double amount) {
        if (amount <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "amount must be positive");
        }
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        if (type == OperationType.DEBIT && amount > account.getBalance()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Insufficient funds");
        }
        account.setBalance(type == OperationType.DEBIT
                ? account.getBalance() - amount
                : account.getBalance() + amount);
        bankAccountRepository.save(account);

        AccountOperation operation = new AccountOperation();
        operation.setAccountId(accountId);
        operation.setType(type);
        operation.setAmount(amount);
        operation.setCreatedAt(Instant.now());
        AccountOperation saved = operationRepository.save(operation);

        events.publishEvent(new OperationEvent(UUID.randomUUID().toString(), accountId, type, amount,
                saved.getCreatedAt().toString()));
        return saved;
    }

    @Transactional(readOnly = true)
    public List<AccountOperation> byAccount(String accountId) {
        return operationRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    @Transactional(readOnly = true)
    public List<AccountOperation> byAccountForCustomer(String accountId, long customerId) {
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        if (account.getCustomerId() != customerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Account does not belong to the current customer");
        }
        return operationRepository.findByAccountIdOrderByCreatedAtDesc(accountId);
    }

    @Transactional
    public int demo(int count) {
        if (count < 1 || count > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "count must be between 1 and 200");
        }
        List<BankAccount> accounts = bankAccountRepository.findAll();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int generated = 0;
        for (int i = 0; i < count; i++) {
            BankAccount account = accounts.get(random.nextInt(accounts.size()));
            OperationType type = random.nextBoolean() ? OperationType.DEBIT : OperationType.CREDIT;
            double amount = Math.round(random.nextDouble(1.0, 50.0) * 100.0) / 100.0;
            if (type == OperationType.DEBIT && amount > account.getBalance()) {
                continue;
            }
            register(account.getId(), type, amount);
            generated++;
        }
        return generated;
    }
}
