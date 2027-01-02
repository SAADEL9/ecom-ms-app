package com.saad.releveservice.batch;

import com.saad.releveservice.entities.OperationType;
import com.saad.releveservice.feign.EbankClient;
import com.saad.releveservice.feign.dto.StatementAccountData;
import com.saad.releveservice.feign.dto.StatementOperationData;
import com.saad.releveservice.service.StatementMonths;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StatementProcessorTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 11);
    private static final String FROM = "2026-10-31T23:00:00Z";
    private static final String TO = "2026-11-30T23:00:00Z";
    private static final AccountMonth ACCOUNT = new AccountMonth(
            "acc-1", MONTH, StatementMonths.start(MONTH), StatementMonths.end(MONTH));

    private final EbankClient ebankClient = mock(EbankClient.class);
    private final StatementProcessor processor = new StatementProcessor(ebankClient);

    @Test
    void computesOpeningClosingAndTotalsFromMonthOperations() {
        when(ebankClient.getStatementData("acc-1", FROM, TO)).thenReturn(new StatementAccountData(
                "acc-1", 1L, 620.00,
                List.of(
                        new StatementOperationData(1L, "CREDIT", 250.00, Instant.parse("2026-11-05T09:30:00Z")),
                        new StatementOperationData(2L, "DEBIT", 80.50, Instant.parse("2026-11-12T14:15:00Z")),
                        new StatementOperationData(3L, "DEBIT", 40.25, Instant.parse("2026-11-25T16:45:00Z"))),
                749.25));

        StatementCandidate candidate = processor.process(ACCOUNT);

        assertNotNull(candidate);
        assertEquals("acc-1", candidate.accountId());
        assertEquals(1L, candidate.customerId());
        assertEquals("2026-11", candidate.month());
        assertEquals(new BigDecimal("620.00"), candidate.openingBalance());
        assertEquals(new BigDecimal("749.25"), candidate.closingBalance());
        assertEquals(new BigDecimal("250.00"), candidate.totalCredits());
        assertEquals(new BigDecimal("120.75"), candidate.totalDebits());
        assertEquals(3, candidate.lines().size());
        assertEquals(OperationType.CREDIT, candidate.lines().getFirst().type());
        assertEquals(new BigDecimal("250.00"), candidate.lines().getFirst().amount());
        verify(ebankClient).getStatementData("acc-1", FROM, TO);
    }

    @Test
    void roundsEachDoubleHalfUpBeforeSumming() {
        when(ebankClient.getStatementData("acc-1", FROM, TO)).thenReturn(new StatementAccountData(
                "acc-1", 1L, 1.005,
                List.of(
                        new StatementOperationData(1L, "CREDIT", 10.005, Instant.parse("2026-11-10T10:00:00Z")),
                        new StatementOperationData(2L, "DEBIT", 2.675, Instant.parse("2026-11-11T10:00:00Z"))),
                8.344));

        StatementCandidate candidate = processor.process(ACCOUNT);

        assertEquals(new BigDecimal("1.01"), candidate.openingBalance());
        assertEquals(new BigDecimal("10.01"), candidate.totalCredits());
        assertEquals(new BigDecimal("2.68"), candidate.totalDebits());
        assertEquals(new BigDecimal("8.34"), candidate.closingBalance());
        assertEquals(new BigDecimal("10.01"), candidate.lines().get(0).amount());
        assertEquals(new BigDecimal("2.68"), candidate.lines().get(1).amount());
    }

    @Test
    void failsWhenClosingDoesNotEqualOpeningPlusCreditsMinusDebits() {
        when(ebankClient.getStatementData("acc-1", FROM, TO)).thenReturn(new StatementAccountData(
                "acc-1", 1L, 620.00,
                List.of(new StatementOperationData(1L, "CREDIT", 250.00, Instant.parse("2026-11-05T09:30:00Z"))),
                870.01));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> processor.process(ACCOUNT));

        assertEquals(true, ex.getMessage().contains("balance mismatch"));
    }

    @Test
    void filtersAccountWithoutOperations() {
        when(ebankClient.getStatementData("acc-1", FROM, TO)).thenReturn(new StatementAccountData(
                "acc-1", 1L, 620.00, List.of(), 620.00));

        assertNull(processor.process(ACCOUNT));
    }
}
