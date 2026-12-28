package com.saad.ebankbot.discord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class BotTokenProviderTest {

    private static final String TOKEN_URL = "http://keycloak.test/token";

    private MockRestServiceServer server;
    private BotTokenProvider provider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new BotTokenProvider(builder, TOKEN_URL, "ebank-bot", "secret");
    }

    @Test
    void cachesTokenUntilInvalidated() {
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("grant_type=client_credentials")))
                .andRespond(withSuccess("{\"access_token\":\"token-1\",\"expires_in\":300}",
                        MediaType.APPLICATION_JSON));

        assertEquals("token-1", provider.token());
        assertEquals("token-1", provider.token());
        server.verify();

        provider.invalidate();
        server.reset();
        server.expect(requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"access_token\":\"token-2\",\"expires_in\":300}",
                        MediaType.APPLICATION_JSON));

        assertEquals("token-2", provider.token());
        server.verify();
    }

    @Test
    void failedTokenRequestIsReportedAsBadGateway() {
        server.expect(requestTo(TOKEN_URL))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        BotTokenProvider.BotAuthException failure = assertThrows(
                BotTokenProvider.BotAuthException.class, provider::token);
        assertEquals(502, failure.getStatus());
    }
}
