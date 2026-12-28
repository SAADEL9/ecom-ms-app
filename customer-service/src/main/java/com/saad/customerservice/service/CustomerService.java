package com.saad.customerservice.service;

import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.repository.CustomerRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class CustomerService {
    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @McpTool(description = "get all customers")
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @McpTool(description = "get customer by Id")
    public Customer findCustomerById(@McpToolParam(description = "the customer id") Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
    }

    public Optional<Customer> findByKeycloakSub(String keycloakSub) {
        return customerRepository.findByKeycloakSub(keycloakSub);
    }

    @McpTool(description = "create customer")
    public Customer saveCustomer(@McpToolParam(description = "the customer to save") Customer customer) {
        customer.setId(null);
        customer.setKeycloakSub(null);
        return createCustomer(customer);
    }

    /** Shared creation path for seed data and the advisor REST endpoint. */
    public Customer createCustomer(Customer customer) {
        customer.setId(null);
        customer.setKeycloakSub(normalizeSub(customer.getKeycloakSub()));
        assertSubAvailable(customer);
        return customerRepository.save(customer);
    }

    @Transactional
    public Customer linkKeycloakSub(Long id, String keycloakSub) {
        String sub = normalizeSub(keycloakSub);
        if (sub == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "keycloakSub is required");
        }
        Customer customer = customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        customerRepository.findByKeycloakSub(sub)
                .filter(existing -> !Objects.equals(existing.getId(), id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Keycloak user already linked to another customer");
                });
        customer.setKeycloakSub(sub);
        return customerRepository.save(customer);
    }

    private void assertSubAvailable(Customer customer) {
        String sub = customer.getKeycloakSub();
        if (sub == null) {
            return;
        }
        customerRepository.findByKeycloakSub(sub)
                .filter(existing -> !Objects.equals(existing.getId(), customer.getId()))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "Keycloak user already linked to another customer");
                });
    }

    private static String normalizeSub(String keycloakSub) {
        return keycloakSub == null || keycloakSub.isBlank() ? null : keycloakSub.trim();
    }
}
