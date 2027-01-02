package com.saad.releveservice.service;

import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementSummaryResponse;
import com.saad.releveservice.entities.OperationType;
import com.saad.releveservice.entities.Statement;
import com.saad.releveservice.entities.StatementLine;
import com.saad.releveservice.feign.CustomerClient;
import com.saad.releveservice.feign.dto.CustomerSummary;
import com.saad.releveservice.repository.StatementLineRepository;
import com.saad.releveservice.repository.StatementRepository;
import feign.FeignException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StatementQueryServiceTest {

    private final CustomerClient customerClient = mock(CustomerClient.class);
    private final StatementRepository statementRepository = mock(StatementRepository.class);
    private final StatementLineRepository lineRepository = mock(StatementLineRepository.class);
    private final StatementQueryService service =
            new StatementQueryService(customerClient, statementRepository, lineRepository);

    @Test
    void listsOnlyStatementsForCustomerIdFromJwtLookup() {
        when(customerClient.getCurrentCustomer()).thenReturn(new CustomerSummary(1L, "Client Un", "c@test", "sub"));
        Statement ownStatement = statement(7L, "acc-1", 1L);
        when(statementRepository.findByCustomerIdOrderByMonthDescAccountIdAsc(1L))
                .thenReturn(List.of(ownStatement));

        List<StatementSummaryResponse> result = service.listMine();

        assertEquals(1, result.size());
        assertEquals(7L, result.getFirst().id());
        assertEquals("2026-11", result.getFirst().month());
        assertEquals(new BigDecimal("620.00"), result.getFirst().openingBalance());
        verify(statementRepository).findByCustomerIdOrderByMonthDescAccountIdAsc(1L);
    }

    @Test
    void returnsDetailAndOperationsForOwnStatement() {
        when(customerClient.getCurrentCustomer()).thenReturn(new CustomerSummary(1L, "Client Un", "c@test", "sub"));
        Statement ownStatement = statement(7L, "acc-1", 1L);
        StatementLine ownLine = line(1L, 10L, OperationType.CREDIT, "250.00");
        when(statementRepository.findById(7L)).thenReturn(Optional.of(ownStatement));
        when(lineRepository.findByStatement_IdOrderByOperationDateAscIdAsc(7L))
                .thenReturn(List.of(ownLine));

        StatementDetailResponse detail = service.detailMine(7L);

        assertEquals(7L, detail.id());
        assertEquals(1, detail.operations().size());
        assertEquals(10L, detail.operations().getFirst().operationId());
        assertEquals(new BigDecimal("250.00"), detail.operations().getFirst().amount());
    }

    @Test
    void returns403ForAnotherCustomersStatementWithoutReadingLines() {
        when(customerClient.getCurrentCustomer()).thenReturn(new CustomerSummary(1L, "Client Un", "c@test", "sub"));
        Statement otherStatement = statement(7L, "acc-2", 2L);
        when(statementRepository.findById(7L)).thenReturn(Optional.of(otherStatement));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.detailMine(7L));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(lineRepository, never()).findByStatement_IdOrderByOperationDateAscIdAsc(7L);
    }

    @Test
    void returns404ForMissingStatement() {
        when(customerClient.getCurrentCustomer()).thenReturn(new CustomerSummary(1L, "Client Un", "c@test", "sub"));
        when(statementRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.detailMine(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void mapsUnlinkedCustomerTo404() {
        Request request = Request.create(Request.HttpMethod.GET,
                "http://customer-service/customers/me", Map.of(), null, StandardCharsets.UTF_8, null);
        Response response = Response.builder()
                .status(404).reason("Not Found").request(request).headers(Map.of()).build();
        when(customerClient.getCurrentCustomer()).thenThrow(FeignException.errorStatus("getCurrentCustomer", response));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.listMine());

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        verify(statementRepository, never()).findByCustomerIdOrderByMonthDescAccountIdAsc(1L);
    }

    @Test
    void mapsNullCustomerTo404() {
        when(customerClient.getCurrentCustomer()).thenReturn(null);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.listMine());

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    private static Statement statement(long id, String accountId, long customerId) {
        Statement statement = mock(Statement.class);
        when(statement.getId()).thenReturn(id);
        when(statement.getAccountId()).thenReturn(accountId);
        when(statement.getCustomerId()).thenReturn(customerId);
        when(statement.getMonth()).thenReturn("2026-11");
        when(statement.getOpeningBalance()).thenReturn(new BigDecimal("620.00"));
        when(statement.getClosingBalance()).thenReturn(new BigDecimal("749.25"));
        when(statement.getTotalCredits()).thenReturn(new BigDecimal("250.00"));
        when(statement.getTotalDebits()).thenReturn(new BigDecimal("120.75"));
        when(statement.getCreatedAt()).thenReturn(Instant.parse("2026-12-01T10:00:00Z"));
        return statement;
    }

    private static StatementLine line(long id, long operationId, OperationType type, String amount) {
        StatementLine line = mock(StatementLine.class);
        when(line.getId()).thenReturn(id);
        when(line.getOperationId()).thenReturn(operationId);
        when(line.getType()).thenReturn(type);
        when(line.getAmount()).thenReturn(new BigDecimal(amount));
        when(line.getOperationDate()).thenReturn(Instant.parse("2026-11-05T09:30:00Z"));
        return line;
    }
}
