package com.saad.customerservice.controller;

import com.saad.customerservice.config.SecurityConfig;
import com.saad.customerservice.entities.Customer;
import com.saad.customerservice.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerController.class)
@Import({SecurityConfig.class, CustomerControllerSecurityTest.TestJwtConfig.class})
class CustomerControllerSecurityTest {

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
    private CustomerService customerService;

    @Test
    void anonymousRequestsAndMcpAreUnauthorized() throws Exception {
        mvc.perform(get("/customers")).andExpect(status().isUnauthorized());
        mvc.perform(get("/customers/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/customers").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/customers/1/keycloak-sub")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"keycloakSub\":\"sub-1\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp/probe")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientCannotListCreateLinkCustomersOrUseMcp() throws Exception {
        clearInvocations(customerService);

        mvc.perform(get("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\",\"email\":\"x@test\",\"keycloakSub\":\"sub-hijack\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/customers/1/keycloak-sub")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"keycloakSub\":\"sub-1\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(customerService);
    }

    @Test
    void clientCanReadOnlyOwnCustomer() throws Exception {
        Customer own = Customer.builder().id(1L).name("A").email("a@test").keycloakSub("sub-1").build();
        when(customerService.findByKeycloakSub("sub-1")).thenReturn(Optional.of(own));
        when(customerService.findCustomerById(1L)).thenReturn(own);
        when(customerService.findCustomerById(2L))
                .thenReturn(Customer.builder().id(2L).keycloakSub("sub-2").build());

        mvc.perform(get("/customers/me")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/customers/1")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
        mvc.perform(get("/customers/2")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void clientMeReturnsNotFoundWhenNotLinked() throws Exception {
        when(customerService.findByKeycloakSub("sub-x")).thenReturn(Optional.empty());

        mvc.perform(get("/customers/me")
                        .with(jwt().jwt(j -> j.subject("sub-x"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void conseillerCanListCreateAndLinkCustomers() throws Exception {
        when(customerService.getAllCustomers())
                .thenReturn(List.of(Customer.builder().id(1L).name("A").email("a@test").build()));
        when(customerService.createCustomer(any(Customer.class)))
                .thenReturn(Customer.builder().id(2L).name("B").email("b@test").build());
        when(customerService.linkKeycloakSub(1L, "sub-1"))
                .thenReturn(Customer.builder().id(1L).name("A").keycloakSub("sub-1").build());

        mvc.perform(get("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("A"));
        mvc.perform(post("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"B\",\"email\":\"b@test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2));
        mvc.perform(put("/customers/1/keycloak-sub")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"keycloakSub\":\"sub-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.keycloakSub").value("sub-1"));
    }

    @Test
    void restCreateIgnoresSuppliedId() throws Exception {
        when(customerService.createCustomer(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);

        mvc.perform(post("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":99,\"name\":\"New\",\"email\":\"new@test\"}"))
                .andExpect(status().isOk());

        verify(customerService).createCustomer(captor.capture());
        assertNull(captor.getValue().getId());
    }

    @Test
    void botIsForbiddenFromCustomerRestButAllowedOnMcp() throws Exception {
        mvc.perform(get("/customers")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/customers/me")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isNotFound());
    }
}
