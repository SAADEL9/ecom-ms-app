package com.saad.releveservice.controller;

import com.saad.releveservice.config.SecurityConfig;
import com.saad.releveservice.dto.JobTriggerResponse;
import com.saad.releveservice.dto.StatementDetailResponse;
import com.saad.releveservice.dto.StatementLineResponse;
import com.saad.releveservice.dto.StatementSummaryResponse;
import com.saad.releveservice.entities.OperationType;
import com.saad.releveservice.service.StatementJobService;
import com.saad.releveservice.service.StatementPdfService;
import com.saad.releveservice.service.StatementQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatementController.class)
@Import({SecurityConfig.class, StatementControllerSecurityTest.TestJwtConfig.class})
class StatementControllerSecurityTest {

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
    private StatementJobService statementJobService;

    @MockitoBean
    private StatementQueryService statementQueryService;

    @MockitoBean
    private StatementPdfService statementPdfService;

    @Test
    void anonymousRequestsAreUnauthorized() throws Exception {
        mvc.perform(post("/statements/jobs").param("month", "2026-11"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/statements")).andExpect(status().isUnauthorized());
        mvc.perform(get("/statements/7")).andExpect(status().isUnauthorized());
        mvc.perform(get("/statements/7/pdf")).andExpect(status().isUnauthorized());
        verifyNoInteractions(statementJobService, statementQueryService, statementPdfService);
    }

    @Test
    void onlyConseillerCanTriggerJobAndOnlyClientCanReadStatements() throws Exception {
        when(statementJobService.trigger("2026-11"))
                .thenReturn(new JobTriggerResponse(5L, "2026-11", "COMPLETED"));

        mvc.perform(post("/statements/jobs").param("month", "2026-11")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/statements/jobs").param("month", "2026-11")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.executionId").value(5))
                .andExpect(jsonPath("$.month").value("2026-11"))
                .andExpect(jsonPath("$.status").value("COMPLETED"));
        verify(statementJobService).trigger("2026-11");

        for (String path : List.of("/statements", "/statements/7", "/statements/7/pdf")) {
            mvc.perform(get(path)
                            .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                    .andExpect(status().isForbidden());
        }
        verifyNoInteractions(statementQueryService, statementPdfService);
    }

    @Test
    void clientCanListSourceDetailAndDownloadPdf() throws Exception {
        StatementDetailResponse detail = detail(7L);
        when(statementQueryService.listMine()).thenReturn(List.of(new StatementSummaryResponse(
                7L, "acc-1", "2026-11",
                new BigDecimal("620.00"), new BigDecimal("749.25"),
                new BigDecimal("250.00"), new BigDecimal("120.75"),
                Instant.parse("2026-12-01T10:00:00Z"))));
        when(statementQueryService.detailMine(7L)).thenReturn(detail);
        byte[] pdf = "%PDF-1.4 test".getBytes(StandardCharsets.ISO_8859_1);
        when(statementPdfService.render(detail)).thenReturn(pdf);

        mvc.perform(get("/statements")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].accountId").value("acc-1"))
                .andExpect(jsonPath("$[0].month").value("2026-11"))
                .andExpect(jsonPath("$[0].openingBalance").value(620.00))
                .andExpect(jsonPath("$[0].closingBalance").value(749.25));

        mvc.perform(get("/statements/7")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.operations[0].amount").value(250.00))
                .andExpect(jsonPath("$.operations[0].type").value("CREDIT"));

        mvc.perform(get("/statements/7/pdf")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        containsString("releve-2026-11-acc-1.pdf")))
                .andExpect(content().bytes(pdf));
    }

    @Test
    void anotherClientsStatementReturns403ForDetailAndPdf() throws Exception {
        when(statementQueryService.detailMine(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.FORBIDDEN, "not yours"));

        mvc.perform(get("/statements/99")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/statements/99/pdf")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        verifyNoInteractions(statementPdfService);
    }

    private static StatementDetailResponse detail(long id) {
        return new StatementDetailResponse(
                id, "acc-1", "2026-11",
                new BigDecimal("620.00"), new BigDecimal("749.25"),
                new BigDecimal("250.00"), new BigDecimal("120.75"),
                Instant.parse("2026-12-01T10:00:00Z"),
                List.of(new StatementLineResponse(1L, 10L, OperationType.CREDIT,
                        new BigDecimal("250.00"), Instant.parse("2026-11-05T09:30:00Z"))));
    }
}
