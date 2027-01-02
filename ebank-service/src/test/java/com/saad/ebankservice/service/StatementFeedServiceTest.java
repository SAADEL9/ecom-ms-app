package com.saad.ebankservice.service;

import com.saad.ebankservice.dto.AccountIdPageResponse;
import com.saad.ebankservice.dto.StatementAccountDataResponse;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.repository.AccountOperationRepository;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StatementFeedServiceTest {

    private static final Instant FROM = Instant.parse("2026-10-31T23:00:00Z");
    private static final Instant TO = Instant.parse("2026-11-30T23:00:00Z");

    private final BankAccountRepository accounts = mock(BankAccountRepository.class);
    private final AccountOperationRepository operations = mock(AccountOperationRepository.class);
    private final StatementFeedService service = new StatementFeedService(accounts, operations);

    @Test
    void computesOpeningAndClosingFromCurrentBalanceAndAllOperationsSinceBoundaries() {
        when(accounts.findById("acc-1")).thenReturn(Optional.of(account("acc-1", 1L, 819.25)));
        when(operations.findByAccountIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAscIdAsc("acc-1", FROM))
                .thenReturn(List.of(
                        op(1L, "acc-1", OperationType.CREDIT, 250.00, "2026-11-05T09:30:00Z"),
                        op(2L, "acc-1", OperationType.DEBIT, 80.50, "2026-11-12T14:15:00Z"),
                        op(3L, "acc-1", OperationType.DEBIT, 40.25, "2026-11-25T16:45:00Z"),
                        op(4L, "acc-1", OperationType.CREDIT, 100.00, "2026-11-30T23:00:00Z"),
                        op(5L, "acc-1", OperationType.DEBIT, 30.00, "2026-12-10T15:30:00Z")));

        StatementAccountDataResponse data = service.statementData("acc-1", FROM, TO);

        assertEquals("acc-1", data.accountId());
        assertEquals(1L, data.customerId());
        assertEquals(new BigDecimal("620.00"), data.openingBalance());
        assertEquals(new BigDecimal("749.25"), data.closingBalance());
        assertEquals(3, data.monthOperations().size());
        assertEquals(List.of(1L, 2L, 3L), data.monthOperations().stream().map(o -> o.id()).toList());
    }

    @Test
    void roundsEachDoubleHalfUpBeforeSumming() {
        when(accounts.findById("acc-2")).thenReturn(Optional.of(account("acc-2", 2L, 1.005)));
        when(operations.findByAccountIdAndCreatedAtGreaterThanEqualOrderByCreatedAtAscIdAsc("acc-2", FROM))
                .thenReturn(List.of(
                        op(6L, "acc-2", OperationType.CREDIT, 10.005, "2026-11-10T10:00:00Z")));

        StatementAccountDataResponse data = service.statementData("acc-2", FROM, TO);

        assertEquals(new BigDecimal("10.01"), data.monthOperations().getFirst().amount());
        assertEquals(new BigDecimal("-9.00"), data.openingBalance());
        assertEquals(new BigDecimal("1.01"), data.closingBalance());
    }

    @Test
    void paginatesDistinctAccountIdsWithOperations() {
        when(operations.findAccountIdsWithOperations(eq(FROM), eq(TO), eq(PageRequest.of(0, 2))))
                .thenReturn(new PageImpl<>(List.of("acc-1", "acc-2"), PageRequest.of(0, 2), 3));

        AccountIdPageResponse response = service.accountIdsWithOperations(FROM, TO, 0, 2);

        assertEquals(List.of("acc-1", "acc-2"), response.accountIds());
        assertEquals(3, response.totalElements());
        assertEquals(2, response.totalPages());
    }

    @Test
    void rejectsInvalidRangesAndPagination() {
        assertBadRequest(() -> service.accountIdsWithOperations(TO, FROM, 0, 10));
        assertBadRequest(() -> service.accountIdsWithOperations(FROM, TO, -1, 10));
        assertBadRequest(() -> service.accountIdsWithOperations(FROM, TO, 0, 201));

        ResponseStatusException notFound = assertThrows(ResponseStatusException.class,
                () -> service.statementData("missing", FROM, TO));
        assertEquals(HttpStatus.NOT_FOUND, notFound.getStatusCode());
    }

    @Test
    void statementDataRunsInOneReadOnlyRepeatableReadTransaction() throws Exception {
        Method method = StatementFeedService.class.getMethod(
                "statementData", String.class, Instant.class, Instant.class);
        Transactional transactional = method.getAnnotation(Transactional.class);

        assertTrue(transactional.readOnly());
        assertEquals(Isolation.REPEATABLE_READ, transactional.isolation());
    }

    private static void assertBadRequest(Runnable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action::run);
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    private static BankAccount account(String id, long customerId, double balance) {
        return BankAccount.builder()
                .id(id)
                .customerId(customerId)
                .balance(balance)
                .type("CURRENT")
                .build();
    }

    private static AccountOperation op(long id, String accountId, OperationType type,
                                       double amount, String createdAt) {
        AccountOperation operation = new AccountOperation();
        operation.setId(id);
        operation.setAccountId(accountId);
        operation.setType(type);
        operation.setAmount(amount);
        operation.setCreatedAt(Instant.parse(createdAt));
        return operation;
    }
}
