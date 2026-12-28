package com.saad.creditservice.controller;

import com.saad.creditservice.config.SecurityConfig;
import com.saad.creditservice.dto.DiscordLinkCodeResponse;
import com.saad.creditservice.dto.DiscordLinkResponse;
import com.saad.creditservice.dto.DiscordLinkStatus;
import com.saad.creditservice.service.DiscordLinkService;
import org.junit.jupiter.api.Test;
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

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DiscordLinkController.class)
@Import({SecurityConfig.class, DiscordLinkControllerTest.TestJwtConfig.class})
class DiscordLinkControllerTest {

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
    private DiscordLinkService service;

    @Test
    void clientCanCreateLinkCodeWithSubjectFromJwt() throws Exception {
        when(service.createCode("sub-1"))
                .thenReturn(new DiscordLinkCodeResponse("ABCD2345EFGH6789", Instant.parse("2026-12-28T12:05:00Z")));

        mvc.perform(post("/api/discord/link-code")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ABCD2345EFGH6789"));
    }

    @Test
    void wrongRolesAreForbidden() throws Exception {
        mvc.perform(post("/api/discord/link")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CODE\",\"discordUserId\":\"123456789012345678\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/discord/link-code")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/discord/link-code")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/discord/link/123456789012345678")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/discord/link")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void anonymousRequestsAreUnauthorized() throws Exception {
        mvc.perform(post("/api/discord/link-code")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/discord/link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CODE\",\"discordUserId\":\"123456789012345678\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mcpRequiresBotRole() throws Exception {
        mvc.perform(post("/mcp/probe")).andExpect(status().isUnauthorized());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp/probe")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void botLinksAndLooksUpDiscordUser() throws Exception {
        when(service.link("CODE", "123456789012345678"))
                .thenReturn(new DiscordLinkResponse("sub-1", "123456789012345678", Instant.parse("2026-12-28T12:00:00Z")));

        mvc.perform(post("/api/discord/link")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CODE\",\"discordUserId\":\"123456789012345678\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("sub-1"));

        when(service.lookup("123456789012345678")).thenReturn(Optional.of("sub-1"));
        mvc.perform(get("/api/discord/link/123456789012345678")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customerId").value("sub-1"));
    }

    @Test
    void botLookupReturnsNotFoundWhenUnlinked() throws Exception {
        when(service.lookup("123456789012345678")).thenReturn(Optional.empty());

        mvc.perform(get("/api/discord/link/123456789012345678")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void clientCanReadStatusAndUnlinkOwnAccount() throws Exception {
        when(service.status("sub-1")).thenReturn(Optional.of(new DiscordLinkStatus(true, "123456789012345678")));

        mvc.perform(get("/api/discord/link")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.linked").value(true))
                .andExpect(jsonPath("$.discordUserId").value("123456789012345678"));

        mvc.perform(delete("/api/discord/link")
                        .with(jwt().jwt(j -> j.subject("sub-1"))
                                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isNoContent());

        verify(service).unlink("sub-1");
    }

    @Test
    void invalidDiscordIdIsRejected() throws Exception {
        mvc.perform(post("/api/discord/link")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_BOT")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"CODE\",\"discordUserId\":\"not-a-snowflake\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
