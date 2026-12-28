package com.saad.ebankbot.discord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class DiscordLinkClientTest {

    private static final String GATEWAY = "http://gateway.test";
    private static final String TOKEN_URL = "http://keycloak.test/token";

    private MockRestServiceServer server;
    private DiscordLinkClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        BotTokenProvider tokens = new BotTokenProvider(builder, TOKEN_URL, "ebank-bot", "secret");
        client = new DiscordLinkClient(builder, GATEWAY, tokens);
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("grant_type=client_credentials")))
                .andRespond(withSuccess("{\"access_token\":\"bot-token\",\"expires_in\":300}",
                        MediaType.APPLICATION_JSON));
    }

    @Test
    void lookupReturnsCustomerIdUsingClientCredentialsToken() {
        server.expect(requestTo(GATEWAY + "/api/discord/link/123456789012345678"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer bot-token"))
                .andRespond(withSuccess("{\"customerId\":\"sub-1\"}", MediaType.APPLICATION_JSON));

        assertEquals(Optional.of("sub-1"), client.findCustomerId("123456789012345678"));
        server.verify();
    }

    @Test
    void lookupReturnsEmptyOnNotFound() {
        server.expect(requestTo(GATEWAY + "/api/discord/link/123456789012345678"))
                .andExpect(header("Authorization", "Bearer bot-token"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.NOT_FOUND));

        assertEquals(Optional.empty(), client.findCustomerId("123456789012345678"));
        server.verify();
    }

    @Test
    void linkSendsCodeAndDiscordIdWithBotToken() {
        server.expect(requestTo(GATEWAY + "/api/discord/link"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer bot-token"))
                .andExpect(content().json("{\"code\":\"CODE123\",\"discordUserId\":\"123456789012345678\"}"))
                .andRespond(withSuccess("{\"customerId\":\"sub-1\"}", MediaType.APPLICATION_JSON));

        assertDoesNotThrow(() -> client.link("CODE123", "123456789012345678"));
        server.verify();
    }

    @Test
    void linkMapsConflictAndRateLimitMessages() {
        server.expect(requestTo(GATEWAY + "/api/discord/link"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.CONFLICT));
        server.expect(requestTo(GATEWAY + "/api/discord/link"))
                .andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));

        DiscordLinkClient.DiscordLinkException conflict = assertThrows(
                DiscordLinkClient.DiscordLinkException.class,
                () -> client.link("CODE123", "123456789012345678"));
        assertEquals(409, conflict.getStatus());
        assertTrue(conflict.getMessage().contains("already"));

        DiscordLinkClient.DiscordLinkException limited = assertThrows(
                DiscordLinkClient.DiscordLinkException.class,
                () -> client.link("CODE123", "123456789012345678"));
        assertEquals(429, limited.getStatus());
        assertTrue(limited.getMessage().contains("Too many"));
        server.verify();
    }
}
