package com.saad.ebankservice.controller;

import com.saad.ebankservice.dto.OperationRequest;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.service.OperationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/operations")
@RequiredArgsConstructor
public class OperationController {

    private final OperationService operationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public AccountOperation create(@Valid @RequestBody OperationRequest request) {
        return operationService.register(request.accountId(), request.type(), request.amount());
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<AccountOperation> byAccount(@RequestParam String accountId) {
        return operationService.byAccount(accountId);
    }

    @PostMapping("/demo")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Map<String, Integer> demo(@RequestParam(defaultValue = "20") int count) {
        return Map.of("generated", operationService.demo(count));
    }
}
