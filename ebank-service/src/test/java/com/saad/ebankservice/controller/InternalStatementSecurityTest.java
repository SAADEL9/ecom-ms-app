package com.saad.ebankservice.controller;

import com.saad.ebankservice.config.SecurityConfig;
import com.saad.ebankservice.dto.AccountIdPageResponse;
import com.saad.ebankservice.dto.StatementAccountDataResponse;
import com.saad.ebankservice.dto.StatementOperationResponse;
import com.saad.ebankservice.entities.OperationType;
import com.saad.ebankservice.service.StatementFeedService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(InternalStatementController.class)
@Import({SecurityConfig.class, InternalStatementSecurityTest.TestJwtConfig.class})
class InternalStatementSecurityTest {

    private static final String FROM = "2026-10-31T23:00:00Z";
    private static final String TO = "2026-11-30T23:00:00Z";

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
    private StatementFeedService statementFeedService;

    @Test
    void onlyReleveServiceRoleCanCallInternalEndpoints() throws Exception {
        mvc.perform(get("/internal/statements/accounts")
                        .param("from", FROM).param("to", TO))
                .andExpect(status().isUnauthorized());

        for (String role : List.of("CLIENT", "CONSEILLER", "BOT")) {
            mvc.perform(get("/internal/statements/accounts")
                            .param("from", FROM).param("to", TO)
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/internal/statements/accounts/acc-1")
                            .param("from", FROM).param("to", TO)
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role))))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(statementFeedService);
    }

    @Test
    void releveServiceCanReadPaginatedIdsAndStatementData() throws Exception {
        when(statementFeedService.accountIdsWithOperations(any(Instant.class), any(Instant.class), anyInt(), anyInt()))
                .thenReturn(new AccountIdPageResponse(List.of("acc-1"), 0, 100, 1, 1));
        when(statementFeedService.statementData(eq("acc-1"), any(Instant.class), any(Instant.class)))
                .thenReturn(new StatementAccountDataResponse(
                        "acc-1", 1L, new BigDecimal("620.00"),
                        List.of(new StatementOperationResponse(1L, OperationType.CREDIT,
                                new BigDecimal("250.00"), Instant.parse("2026-11-05T09:30:00Z"))),
                        new BigDecimal("749.25")));

        mvc.perform(get("/internal/statements/accounts")
                        .param("from", FROM).param("to", TO).param("page", "0").param("size", "100")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_RELEVE_SERVICE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountIds[0]").value("acc-1"))
                .andExpect(jsonPath("$.totalElements").value(1));

        mvc.perform(get("/internal/statements/accounts/acc-1")
                        .param("from", FROM).param("to", TO)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_RELEVE_SERVICE"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value(1))
                .andExpect(jsonPath("$.openingBalance").value(620.00))
                .andExpect(jsonPath("$.closingBalance").value(749.25))
                .andExpect(jsonPath("$.monthOperations[0].amount").value(250.00));
    }
}
