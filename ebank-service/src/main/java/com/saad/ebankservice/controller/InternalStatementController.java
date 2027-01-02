package com.saad.ebankservice.controller;

import com.saad.ebankservice.dto.AccountIdPageResponse;
import com.saad.ebankservice.dto.StatementAccountDataResponse;
import com.saad.ebankservice.service.StatementFeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/internal/statements")
@PreAuthorize("hasRole('RELEVE_SERVICE')")
@RequiredArgsConstructor
public class InternalStatementController {

    private final StatementFeedService statementFeedService;

    @GetMapping("/accounts")
    public AccountIdPageResponse accountIdsWithOperations(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "100") int size) {
        return statementFeedService.accountIdsWithOperations(from, to, page, size);
    }

    @GetMapping("/accounts/{accountId}")
    public StatementAccountDataResponse statementData(
            @PathVariable String accountId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return statementFeedService.statementData(accountId, from, to);
    }
}
