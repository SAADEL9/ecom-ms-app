package com.saad.ebankservice.controller;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.service.EbankService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class EbankRestController {
    private final EbankService ebankService;

    public EbankRestController(EbankService ebankService) {
        this.ebankService = ebankService;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public List<BankAccount> getAllBankAccounts(Authentication authentication) {
        if (isAdvisor(authentication)) {
            return ebankService.getAllBankAccounts();
        }
        return ebankService.getBankAccountsForCurrentCustomer();
    }

    @GetMapping("/accounts/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public BankAccount getBankAccountById(@PathVariable String id, Authentication authentication) {
        if (isAdvisor(authentication)) {
            return ebankService.getBankAccountById(id);
        }
        return ebankService.getBankAccountForCurrentCustomer(id);
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasRole('CONSEILLER')")
    public BankAccount save(@RequestBody BankAccount bankAccount) {
        return ebankService.save(bankAccount);
    }

    private static boolean isAdvisor(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CONSEILLER"));
    }
}
