package com.saad.releveservice.service;

import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementLineResponse;
import com.saad.releveservice.dto.StatementSummaryResponse;
import com.saad.releveservice.entities.Statement;
import com.saad.releveservice.entities.StatementLine;
import com.saad.releveservice.feign.CustomerClient;
import com.saad.releveservice.feign.dto.CustomerSummary;
import com.saad.releveservice.repository.StatementLineRepository;
import com.saad.releveservice.repository.StatementRepository;
import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StatementQueryService {

    private final CustomerClient customerClient;
    private final StatementRepository statementRepository;
    private final StatementLineRepository statementLineRepository;

    public StatementQueryService(CustomerClient customerClient,
                                 StatementRepository statementRepository,
                                 StatementLineRepository statementLineRepository) {
        this.customerClient = customerClient;
        this.statementRepository = statementRepository;
        this.statementLineRepository = statementLineRepository;
    }

    public List<StatementSummaryResponse> listMine() {
        long customerId = currentCustomerId();
        return statementRepository.findByCustomerIdOrderByMonthDescAccountIdAsc(customerId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    public StatementDetailResponse detailMine(long id) {
        long customerId = currentCustomerId();
        Statement statement = statementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Statement not found"));
        if (statement.getCustomerId() != customerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Statement does not belong to the current customer");
        }
        List<StatementLineResponse> operations = statementLineRepository
                .findByStatement_IdOrderByOperationDateAscIdAsc(id)
                .stream()
                .map(this::toLine)
                .toList();
        return new StatementDetailResponse(
                statement.getId(),
                statement.getAccountId(),
                statement.getMonth(),
                statement.getOpeningBalance(),
                statement.getClosingBalance(),
                statement.getTotalCredits(),
                statement.getTotalDebits(),
                statement.getCreatedAt(),
                operations);
    }

    private long currentCustomerId() {
        try {
            CustomerSummary customer = customerClient.getCurrentCustomer();
            if (customer == null || customer.id() == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No bank customer linked to this account");
            }
            return customer.id();
        } catch (FeignException e) {
            if (e.status() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No bank customer linked to this account");
            }
            throw e;
        }
    }

    private StatementSummaryResponse toSummary(Statement statement) {
        return new StatementSummaryResponse(
                statement.getId(),
                statement.getAccountId(),
                statement.getMonth(),
                statement.getOpeningBalance(),
                statement.getClosingBalance(),
                statement.getTotalCredits(),
                statement.getTotalDebits(),
                statement.getCreatedAt());
    }

    private StatementLineResponse toLine(StatementLine line) {
        return new StatementLineResponse(
                line.getId(),
                line.getOperationId(),
                line.getType(),
                line.getAmount(),
                line.getOperationDate());
    }
}
