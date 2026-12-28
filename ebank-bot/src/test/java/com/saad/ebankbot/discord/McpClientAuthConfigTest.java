package com.saad.ebankbot.discord;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class McpClientAuthConfigTest {

    @Test
    void addsBearerTokenToMcpRequests() {
        BotTokenProvider tokens = mock(BotTokenProvider.class);
        when(tokens.token()).thenReturn("bot-token");

        McpSyncHttpClientRequestCustomizer customizer =
                new McpClientAuthConfig().botTokenRequestCustomizer(tokens);
        URI endpoint = URI.create("http://localhost:8059/mcp");
        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint);

        customizer.customize(builder, "POST", endpoint, "{}", null);

        assertEquals("Bearer bot-token",
                builder.build().headers().firstValue("Authorization").orElseThrow());
    }
}
