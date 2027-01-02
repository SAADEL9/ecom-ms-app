package com.saad.ebankservice.service;

import com.saad.ebankservice.dto.AccountIdPageResponse;
import com.saad.ebankservice.dto.StatementAccountDataResponse;
import com.saad.ebankservice.dto.StatementOperationResponse;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class StatementFeedService {

    private static final int MAX_PAGE_SIZE = 200;
    private static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final BankAccountRepository bankAccountRepository;
    private final AccountOperationRepository operationRepository;

    public StatementFeedService(BankAccountRepository bankAccountRepository,
                                AccountOperationRepository operationRepository) {
        this.bankAccountRepository = bankAccountRepository;
        this.operationRepository = operationRepository;
    }

    @Transactional(readOnly = true)
    public AccountIdPageResponse accountIdsWithOperations(Instant from, Instant to, int page, int size) {
        validateRange(from, to);
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        Page<String> result = operationRepository.findAccountIdsWithOperations(
                from, to, PageRequest.of(page, size));
        return new AccountIdPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public StatementAccountDataResponse statementData(String accountId, Instant from, Instant to) {
        validateRange(from, to);
        BankAccount account = bankAccountRepository.findById(accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));

        List<AccountOperation> operations = operationRepository
                .findByAccountIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAscIdAsc(accountId, from);

        BigDecimal currentBalance = money(account.getBalance());
        BigDecimal netSinceFrom = ZERO_MONEY;
        BigDecimal netSinceTo = ZERO_MONEY;
        List<StatementOperationResponse> monthOperations = new ArrayList<>();

        for (AccountOperation operation : operations) {
            BigDecimal amount = money(operation.getAmount());
            BigDecimal signedAmount = operation.getType() == OperationType.CREDIT ? amount : amount.negate();
            netSinceFrom = netSinceFrom.add(signedAmount);
            if (operation.getCreatedAt().isBefore(to)) {
                monthOperations.add(new StatementOperationResponse(
                        operation.getId(),
                        operation.getType(),
                        amount,
                        operation.getCreatedAt()));
            } else {
                netSinceTo = netSinceTo.add(signedAmount);
            }
        }

        BigDecimal openingBalance = currentBalance.subtract(netSinceFrom);
        BigDecimal closingBalance = currentBalance.subtract(netSinceTo);
        return new StatementAccountDataResponse(
                account.getId(),
                account.getCustomerId(),
                openingBalance,
                monthOperations,
                closingBalance);
    }

    private static void validateRange(Instant from, Instant to) {
        if (from == null || to == null || !from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be before to");
        }
    }

    private static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
