package com.saad.ebankservice.controller;

import com.saad.ebankservice.dto.OperationRequest;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.service.EbankService;
import com.saad.ebankservice.service.OperationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/operations")
@RequiredArgsConstructor
public class OperationController {

    private final OperationService operationService;
    private final EbankService ebankService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountOperation create(@Valid @RequestBody OperationRequest request) {
        return operationService.register(request.accountId(), request.type(), request.amount());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public List<AccountOperation> byAccount(@RequestParam String accountId, Authentication authentication) {
        if (isAdvisor(authentication)) {
            return operationService.byAccount(accountId);
        }
        return operationService.byAccountForCustomer(accountId, ebankService.currentCustomerId());
    }

    @PostMapping("/demo")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Map<String, Integer> demo(@RequestParam(defaultValue = "20") int count) {
        return Map.of("generated", operationService.demo(count));
    }

    private static boolean isAdvisor(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CONSEILLER"));
    }
}
