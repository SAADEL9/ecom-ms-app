package com.saad.customerservice.controller;

import com.saad.customerservice.dto.KeycloakLinkRequest;
import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@RestController
public class CustomerController {
    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping("/customers")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<Customer> getAllCustomers() {
        return customerService.getAllCustomers();
    }

    @GetMapping("/customers/me")
    @PreAuthorize("hasRole('CLIENT')")
    public Customer getCurrentCustomer(@AuthenticationPrincipal Jwt jwt) {
        return customerService.findByKeycloakSub(jwt.getSubject())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No bank customer linked to this Keycloak user"));
    }

    @GetMapping("customers/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public Customer findCustomerById(@PathVariable Long id,
                                     @AuthenticationPrincipal Jwt jwt,
                                     Authentication authentication) {
        Customer customer = customerService.findCustomerById(id);
        if (!hasRole(authentication, "CONSEILLER")
                && !Objects.equals(jwt.getSubject(), customer.getKeycloakSub())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Customer does not match current user");
        }
        return customer;
    }

    @PostMapping("/customers")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Customer saveCustomer(@RequestBody Customer customer) {
        customer.setId(null);
        return customerService.createCustomer(customer);
    }

    @PutMapping("/customers/{id}/keycloak-sub")
    @PreAuthorize("hasRole('CONSEILLER')")
    public Customer linkKeycloakSub(@PathVariable Long id, @Valid @RequestBody KeycloakLinkRequest request) {
        return customerService.linkKeycloakSub(id, request.keycloakSub());
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_" + role));
    }
}
