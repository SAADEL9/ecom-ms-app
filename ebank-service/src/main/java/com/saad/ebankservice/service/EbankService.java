package com.saad.ebankservice.service;

import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.feign.CustomerRestClient;
import com.saad.ebankservice.model.Customer;
import com.saad.ebankservice.repository.BankAccountRepository;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class EbankService {
    private BankAccountRepository bankAccountRepository;
    private CustomerRestClient customerRestClient;

    public EbankService(BankAccountRepository bankAccountRepository, CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    @McpTool(description = "get all bank accounts")
    public List<BankAccount> getAllBankAccounts (){
        return bankAccountRepository.findAll();
    }

    @McpTool(description = "get bank account by id")
    public BankAccount getBankAccountById(@McpToolParam(description = "account id") String id)
    {
        BankAccount bankAccount= bankAccountRepository.findById(id).orElseThrow(()-> new RuntimeException("Account not found"));
        bankAccount.setCustomer(customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    public long currentCustomerId() {
        Customer current = customerRestClient.getCurrentCustomer();
        if (current == null || current.getId() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No bank customer linked to this account");
        }
        return current.getId();
    }

    public List<BankAccount> getBankAccountsForCurrentCustomer() {
        return bankAccountRepository.findByCustomerId(currentCustomerId());
    }

    public BankAccount getBankAccountForCurrentCustomer(String id) {
        long customerId = currentCustomerId();
        BankAccount bankAccount = bankAccountRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        if (bankAccount.getCustomerId() != customerId) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Account does not belong to the current customer");
        }
        bankAccount.setCustomer(customerRestClient.getCustomerById(bankAccount.getCustomerId()));
        return bankAccount;
    }

    @McpTool(description = "create a new  bank account")
    public BankAccount save(@McpToolParam(description = "the bank account to save ( balance , type , customerId)") BankAccount bankAccount)
    {  try{
        Customer customer=customerRestClient.getCustomerById(bankAccount.getCustomerId());
        bankAccount.setId(UUID.randomUUID().toString());
        bankAccount.setCreatedAt(new Date());
        return bankAccountRepository.save(bankAccount); } catch (Exception e) {
        throw new RuntimeException(e.getMessage());
    }
    }
}
