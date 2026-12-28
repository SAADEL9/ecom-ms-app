package com.saad.creditservice.controller;

import com.saad.creditservice.config.SecurityConfig;
import com.saad.creditservice.dto.CreditNotificationResponse;
import com.saad.creditservice.entities.CreditNotification;
import com.saad.creditservice.entities.CreditStatus;
import com.saad.creditservice.service.CreditNotificationService;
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

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CreditNotificationController.class)
@Import({SecurityConfig.class, CreditNotificationControllerTest.TestJwtConfig.class})
class CreditNotificationControllerTest {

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
    private CreditNotificationService service;

    @Test
    void clientListsOnlyOwnNotifications() throws Exception {
        CreditNotification n = new CreditNotification();
        n.setEventId("evt-1");
        n.setCustomerId("sub-1");
        n.setReference("CR-1");
        n.setStatus(CreditStatus.REFUSEE);
        n.setReason("too risky");
        n.setDecidedAt(Instant.parse("2026-12-28T12:00:00Z"));
        when(service.forCustomer("sub-1")).thenReturn(List.of(n));

        mvc.perform(get("/notifications")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-1"))
                .andExpect(jsonPath("$[0].reference").value("CR-1"))
                .andExpect(jsonPath("$[0].status").value("REFUSEE"))
                .andExpect(jsonPath("$[0].reason").value("too risky"));
        verify(service).forCustomer("sub-1");
    }

    @Test
    void onlyClientsCanListNotifications() throws Exception {
        mvc.perform(get("/notifications")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/notifications")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/notifications")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
