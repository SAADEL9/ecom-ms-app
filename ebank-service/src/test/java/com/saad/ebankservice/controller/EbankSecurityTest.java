package com.saad.ebankservice.controller;

import com.saad.ebankservice.config.SecurityConfig;
import com.saad.ebankservice.entities.AccountOperation;
import com.saad.ebankservice.entities.BankAccount;
import com.saad.ebankservice.service.EbankService;
import com.saad.ebankservice.service.OperationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({EbankRestController.class, OperationController.class})
@Import({SecurityConfig.class, EbankSecurityTest.TestJwtConfig.class})
class EbankSecurityTest {

    @TestConfiguration
    static class TestJwtConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> {
                throw new UnsupportedOperationException("decoder not used in tests");
            };
        }
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private EbankService ebankService;

    @MockitoBean
    private OperationService operationService;

    @Test
    void anonymousRequestsAndMcpAreUnauthorized() throws Exception {
        mvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/operations?accountId=acc-1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/operations").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp/probe")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientCanOnlyReadOwnAccountsAndOperations() throws Exception {
        BankAccount own = BankAccount.builder().id("acc-1").customerId(42).build();
        AccountOperation operation = new AccountOperation();
        operation.setAccountId("acc-1");
        when(ebankService.getBankAccountsForCurrentCustomer()).thenReturn(List.of(own));
        when(ebankService.getBankAccountForCurrentCustomer("acc-1")).thenReturn(own);
        when(ebankService.getBankAccountForCurrentCustomer("acc-2"))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "not yours"));
        when(ebankService.currentCustomerId()).thenReturn(42L);
        when(operationService.byAccountForCustomer("acc-1", 42L)).thenReturn(List.of(operation));
        when(operationService.byAccountForCustomer("acc-2", 42L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "not yours"));

        mvc.perform(get("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("acc-1"));
        mvc.perform(get("/accounts/acc-1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("acc-1"));
        mvc.perform(get("/accounts/acc-2")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/operations?accountId=acc-1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountId").value("acc-1"));
        mvc.perform(get("/operations?accountId=acc-2")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());

        verify(ebankService, never()).getAllBankAccounts();
        verify(operationService, never()).byAccount(anyString());
    }

    @Test
    void clientCannotCreateAccountsOrOperationsOrUseMcp() throws Exception {
        mvc.perform(post("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"balance\":100,\"type\":\"CURRENT\",\"customerId\":1}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/operations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"acc-1\",\"type\":\"CREDIT\",\"amount\":10}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(ebankService, operationService);
    }

    @Test
    void unlinkedClientGetsForbidden() throws Exception {
        when(ebankService.getBankAccountsForCurrentCustomer())
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "no linked customer"));

        mvc.perform(get("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void conseillerCanListAndCreateAccountsAndRegisterOperations() throws Exception {
        when(ebankService.getAllBankAccounts())
                .thenReturn(List.of(BankAccount.builder().id("acc-1").customerId(1).build()));
        when(ebankService.save(any(BankAccount.class)))
                .thenReturn(BankAccount.builder().id("acc-2").customerId(1).build());
        AccountOperation operation = new AccountOperation();
        operation.setAccountId("acc-1");
        when(operationService.register(anyString(), any(), anyDouble())).thenReturn(operation);
        when(operationService.byAccount("acc-1")).thenReturn(List.of(operation));

        mvc.perform(get("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("acc-1"));
        mvc.perform(post("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"balance\":100,\"type\":\"CURRENT\",\"customerId\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("acc-2"));
        mvc.perform(post("/operations")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"accountId\":\"acc-1\",\"type\":\"CREDIT\",\"amount\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/operations?accountId=acc-1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].accountId").value("acc-1"));
    }

    @Test
    void botIsForbiddenFromAccountRestButAllowedOnMcp() throws Exception {
        mvc.perform(get("/accounts")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isNotFound());
    }
}
