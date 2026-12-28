package com.saad.ebankbot.discord;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpClientAuthConfig {

    /** MCP servers require the BOT role; send the bot's own client-credentials token. */
    @Bean
    McpSyncHttpClientRequestCustomizer botTokenRequestCustomizer(BotTokenProvider tokens) {
        return (builder, method, endpoint, body, context) ->
                builder.setHeader("Authorization", "Bearer " + tokens.token());
    }
}
